package com.clearems.security;

import com.clearems.exception.ConflictException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Accounts implements CommandLineRunner, UserDetailsService {

  @Autowired
  public JdbcTemplate sql;

  @Autowired
  public PasswordEncoder encoder;

  @Autowired
  ObjectProvider<JavaMailSender> mail;

  @Value("${app.demo-only}")
  public boolean demo;

  @Value("${app.admin-password}")
  String admin;

  @Value("${app.hr-password}")
  String hr;

  @Value("${LOCAL_OUTBOX:}")
  String outbox;

  @Value("${APP_ORIGIN:http://localhost:5173}")
  String origin;

  @Value("${MAIL_FROM:no-reply@example.invalid}")
  String from;

  @Value("${ADMIN_EMAIL:}")
  String adminEmail;

  @Value("${HR_EMAIL:}")
  String hrEmail;

  public static class Identity extends User {

    public final long revision;
    public final Long employee;
    public final String role;

    Identity(String login, String hash, String role, long revision, Long employee, boolean enabled) {
      super(
        login,
        hash == null ? "" : hash,
        enabled,
        true,
        true,
        true,
        List.of(new SimpleGrantedAuthority("ROLE_" + role))
      );
      this.revision = revision;
      this.employee = employee;
      this.role = role;
    }
  }

  public JdbcTemplate jdbc() {
    return sql;
  }

  public PasswordEncoder passwords() {
    return encoder;
  }

  public Identity loadUserByUsername(String login) {
    if (demo) throw new UsernameNotFoundException("Disabled");
    return sql
      .query(
        "select * from accounts where login=?",
        (r, i) ->
          new Identity(
            r.getString("login"),
            r.getString("digest"),
            r.getString("authority"),
            r.getLong("revision"),
            r.getObject("employee_id", Long.class),
            r.getBoolean("enabled")
          ),
        login
      )
      .stream()
      .findFirst()
      .orElseThrow(() -> new UsernameNotFoundException("Unknown"));
  }

  public Identity me() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    return a != null && a.getPrincipal() instanceof Identity u ? u : null;
  }

  public boolean stale() {
    var u = me();
    return (
      u != null &&
      (demo ||
        sql.queryForObject(
          "select count(*) from accounts where login=? and revision=? and enabled=true",
          Integer.class,
          u.getUsername(),
          u.revision
        ) == 0)
    );
  }

  public void run(String... args) {
    if (!demo) {
      bootstrap("admin", admin);
      bootstrap("hr", hr);
    }
  }

  void bootstrap(String login, String secret) {
    if (
      secret == null ||
      secret.isBlank() ||
      sql.queryForObject("select count(*) from accounts where login=?", Integer.class, login) > 0
    ) return;
    sql.update(
      "insert into accounts(login,digest,authority,enabled) values(?,?,?,true)",
      login,
      hash(secret),
      login.toUpperCase(Locale.ROOT)
    );
  }

  public void audit(String action) {
    sql.update(
      "insert into events(happened,actor,action_name) values(?,?,?)",
      System.currentTimeMillis(),
      me() == null ? "anonymous" : me().getUsername(),
      action
    );
  }

  public void notifyUser(String login, String body) {
    sql.update(
      "insert into notices(recipient,body,created) values(?,?,?)",
      login,
      body,
      System.currentTimeMillis()
    );
  }

  public void guard(Long id) {
    if (
      !me().role.equals("ADMIN") &&
      sql.queryForObject(
        "select count(*) from accounts where employee_id=? and authority<>'EMPLOYEE'",
        Integer.class,
        id
      ) > 0
    ) throw new org.springframework.security.access.AccessDeniedException("Restricted account");
  }

  public void enroll(long id, String email, boolean active) {
    sql.update(
      "insert into accounts(login,employee_id,enabled,authority) values(?,?,?,'EMPLOYEE')",
      email,
      id,
      active
    );
    if (active) issue(email);
  }

  public static String digest(String token) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8))
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException();
    }
  }

  @Transactional
  public void issue(String login) {
    if (demo || (mail.getIfAvailable()==null && outbox.isBlank())) return;
    createLink(login,false);
  }

  public String createLink(String login, boolean manual) {
    var rows = sql.queryForList(
      "select login from accounts where login=? and enabled=true",
      String.class,
      login
    );
    if (rows.isEmpty()) return "";
    login = rows.getFirst();
    String to = switch (login) {
      case "admin" -> adminEmail;
      case "hr" -> hrEmail;
      default -> login;
    };
    byte[] bytes = new byte[32];
    new SecureRandom().nextBytes(bytes);
    String key = HexFormat.of().formatHex(bytes);
    String link = origin + "/#reset=" + key;
    sql.update(
      "update accounts set ticket=?,expires=? where login=?",
      digest(key),
      System.currentTimeMillis() + 1800000,
      login
    );
    if(manual) return link;
    try {
      if (mail.getIfAvailable() != null && !to.isBlank()) {
        var msg = new SimpleMailMessage();
        msg.setFrom(from);
        msg.setTo(to);
        msg.setSubject("Clear EMS · Set your password");
        msg.setText("Use within 30 minutes: " + link);
        mail.getObject().send(msg);
      } else if (!outbox.isBlank()) {
        var dir = Files.createDirectories(
          Path.of(outbox),
          PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------"))
        );
        var file = Files.createTempFile(
          dir,
          "invite-",
          ".txt",
          PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))
        );
        Files.writeString(file, login + "\n" + link + "\n");
      }
    } catch (Exception e) {
      audit("Account email delivery failed");
    }
    return "";
  }

  public String hash(String password) {
    if (
      password == null ||
      password.isBlank() ||
      password.length() < 12 ||
      password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
    ) throw new IllegalArgumentException("Use at least 12 characters and at most 72 bytes.");
    return encoder.encode(password);
  }

  @Transactional
  public void reset(String token, String password) {
    if (demo || token == null || !token.matches("[a-f0-9]{64}")) throw new IllegalArgumentException(
      "Invalid link."
    );
    String code = digest(token);
    var users = sql.queryForList(
      "select login from accounts where ticket=? and expires>? and enabled=true",
      String.class,
      code,
      System.currentTimeMillis()
    );
    if (
      users.isEmpty() ||
      sql.update(
        "update accounts set digest=?,revision=revision+1,ticket=null,expires=null where ticket=? and expires>? and enabled=true",
        hash(password),
        code,
        System.currentTimeMillis()
      ) != 1
    ) throw new ConflictException("Invalid or expired link.");
    notifyUser(users.getFirst(), "Password set successfully.");
    audit("Account password set");
  }
}
