package com.clearems.controller;

import com.clearems.security.Accounts;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  final Accounts accounts;
  final DaoAuthenticationProvider provider;
  final Map<String, Integer> hits = new HashMap<>();
  long minute;

  AuthController(Accounts a) {
    accounts = a;
    provider = new DaoAuthenticationProvider(a);
    provider.setPasswordEncoder(a.passwords());
  }

  synchronized boolean limited(HttpServletRequest req) {
    long now = System.currentTimeMillis() / 60000;
    if (now != minute) {
      hits.clear();
      minute = now;
    }
    return hits.merge(req.getRemoteAddr() + req.getRequestURI(), 1, Integer::sum) > 12;
  }

  public record Input(String username, String password, String token) {
    String login() {
      return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
  }

  @GetMapping("/csrf")
  public Map<String, String> csrf(CsrfToken token) {
    return Map.of("token", token.getToken());
  }

  @PostMapping("/login")
  public ResponseEntity<?> login(@RequestBody Input in, HttpServletRequest req, HttpServletResponse res) {
    if (limited(req)) return ResponseEntity.status(429).build();
    try {
      var auth = provider.authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated(in.login(), in.password())
      );
      ((CredentialsContainer) auth).eraseCredentials();
      req.getSession();
      req.changeSessionId();
      var ctx = SecurityContextHolder.createEmptyContext();
      ctx.setAuthentication(auth);
      SecurityContextHolder.setContext(ctx);
      new HttpSessionSecurityContextRepository().saveContext(ctx, req, res);
      new HttpSessionCsrfTokenRepository().saveToken(null, req, res);
      accounts.audit("Signed in");
      return ResponseEntity.ok(me());
    } catch (AuthenticationException e) {
      accounts.audit("Failed sign-in");
      return ResponseEntity.status(401).build();
    }
  }

  @GetMapping("/session")
  public Map<String, Object> session() {
    return accounts.me() == null ? null : me();
  }

  @GetMapping("/me")
  public Map<String, Object> me() {
    var u = accounts.me();
    return Map.of(
      "role",
      u.role,
      "username",
      u.getUsername(),
      "employeeId",
      u.employee == null ? 0L : u.employee
    );
  }

  @PostMapping("/forgot")
  public ResponseEntity<Void> forgot(@RequestBody Input in, HttpServletRequest req) {
    if (limited(req)) return ResponseEntity.status(429).build();
    accounts.issue(in.login());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/reset")
  public ResponseEntity<Void> reset(@RequestBody Input in, HttpServletRequest req) {
    if (limited(req)) return ResponseEntity.status(429).build();
    accounts.reset(in.token(), in.password());
    return ResponseEntity.noContent().build();
  }
}
