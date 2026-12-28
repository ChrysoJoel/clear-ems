package com.clearems.controller;

import com.clearems.dto.*;
import com.clearems.entity.LeaveStatus;
import com.clearems.exception.*;
import com.clearems.repository.*;
import com.clearems.security.Accounts;
import com.clearems.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Transactional
public class Operations {

  @Autowired
  Accounts a;

  @Autowired
  JdbcTemplate db;

  @Autowired
  EmployeeService people;

  @Autowired
  EmployeeRepository employees;

  @Autowired
  LeaveService requests;

  @Autowired
  LeaveRepository leaves;

  Long own() {
    if (a.me().employee == null) throw new AccessDeniedException("Employee required");
    return a.me().employee;
  }

  @GetMapping("/self/profile")
  EmployeeResponse profile() {
    return people.get(own());
  }

  record Contact(@NotNull @Pattern(regexp = "[+0-9 ()-]{0,30}") String phone) {}

  @PutMapping("/self/profile")
  void contact(@Valid @RequestBody Contact form) {
    employees.findForUpdate(own()).orElseThrow().setPhone(form.phone());
    a.audit("Contact updated");
  }

  record Password(@NotBlank String current, @NotBlank String password) {}

  @PostMapping("/self/password")
  void change(@Valid @RequestBody Password form) {
    var u = a.me();
    if (
      !a.passwords().matches(form.current(), a.loadUserByUsername(u.getUsername()).getPassword())
    ) throw new IllegalArgumentException("Incorrect password.");
    if (
      db.update(
        "update accounts set digest=?,revision=revision+1,ticket=null where login=? and revision=?",
        a.hash(form.password()),
        u.getUsername(),
        u.revision
      ) != 1
    ) throw new ConflictException("Sign in again.");
    a.audit("Password changed");
    a.notifyUser(u.getUsername(), "Your password changed.");
  }

  @GetMapping("/self/leaves")
  List<LeaveResponse> history() {
    return leaves.findByEmployeeIdOrderByIdDesc(own()).stream().map(LeaveResponse::from).toList();
  }

  @PostMapping("/self/leaves")
  LeaveResponse apply(@Valid @RequestBody LeaveForm form) {
    if (!own().equals(form.employeeId())) throw new AccessDeniedException("Wrong employee");
    return requests.create(form);
  }

  @PostMapping("/self/leaves/{id}/cancel")
  void cancel(@PathVariable Long id) {
    requests.cancel(id);
  }

  @GetMapping("/admin/accounts")
  Object users() {
    return db.queryForList(
      "select login,authority,enabled,employee_id,case when digest is null then 0 else 1 end as activated from accounts order by login"
    );
  }

  record Grant(@NotNull @Pattern(regexp = "ADMIN|HR|EMPLOYEE") String role, @NotNull Boolean enabled) {}

  @PutMapping("/admin/accounts/{id}")
  void grant(@PathVariable Long id, @Valid @RequestBody Grant form) {
    if (id.equals(a.me().employee)) throw new ConflictException("Cannot change your own role.");
    var e = employees.findForUpdate(id).orElseThrow(() -> new NotFoundException("Employee not found."));
    if (form.enabled() && !e.isActive()) throw new ConflictException("Reactivate employee first.");
    db.update(
      "update accounts set authority=?,enabled=?,revision=revision+1,ticket=null where employee_id=?",
      form.role(),
      form.enabled(),
      id
    );
    a.audit("Account #" + id + " " + form.role() + " enabled=" + form.enabled());
    a.notifyUser(e.getEmail(), "Your access changed to " + form.role());
  }

  @PostMapping("/admin/invite/{id}")
  void invite(@PathVariable Long id) {
    a.issue(people.get(id).email());
    a.audit("Account link requested #" + id);
  }

  @PostMapping("/admin/link/{id}")
  Map<String,String> link(@PathVariable Long id) {
    var employee = employees.findForUpdate(id).orElseThrow(()->new NotFoundException("Employee not found."));
    String link = a.createLink(employee.getEmail(),true);
    if(link.isBlank()) throw new ConflictException("Enable this account first.");
    a.audit("Manual recovery link created #"+id);
    return Map.of("link",link);
  }

  @GetMapping("/admin/events")
  Object events() {
    return db.queryForList("select * from events order by id desc limit 200");
  }

  @GetMapping("/self/notices")
  Object notices() {
    return db.queryForList(
      "select id,body,created,seen from notices where recipient=? order by id desc limit 200",
      a.me().getUsername()
    );
  }

  @PostMapping("/self/read/{id}")
  void read(@PathVariable Long id) {
    db.update(
      "update notices set seen=true where recipient=? and (id=? or ?=0)",
      a.me().getUsername(),
      id,
      id
    );
  }

  record Policy(
    @NotBlank @Size(max = 80) String organization,
    @NotBlank @Size(max = 60) String zone,
    @NotNull @Pattern(regexp = "[0-9]{2}:[0-9]{2}") String cutoff,
    @Min(0) @Max(366) int casual,
    @Min(0) @Max(366) int sick,
    @Min(0) @Max(366) int earned
  ) {}

  @PutMapping("/admin/policy")
  void policy(@Valid @RequestBody Policy p) {
    try {
      ZoneId.of(p.zone());
      LocalTime.parse(p.cutoff());
    } catch (DateTimeException e) {
      throw new IllegalArgumentException("Invalid zone or start time.");
    }
    db.update(
      "update policy set organization=?,zone=?,cutoff=?,casual=?,sick=?,earned=? where id=1",
      p.organization(),
      p.zone(),
      p.cutoff(),
      p.casual(),
      p.sick(),
      p.earned()
    );
    a.audit("Organization policy updated");
  }

  @GetMapping("/self/policy")
  Map<String, Object> policy() {
    return db.queryForMap("select * from policy where id=1");
  }

  record Manager(Long managerId) {}

  @PutMapping("/employees/{id}/manager")
  void manager(@PathVariable Long id, @RequestBody Manager form) {
    db.queryForObject("select id from policy where id=1 for update", Long.class);
    a.guard(id);
    var seen = new HashSet<Long>();
    seen.add(id);
    for (Long next = form.managerId(); next != null; ) {
      if (!seen.add(next)) throw new ConflictException("Circular reporting line.");
      next = people.get(next).managerId();
    }
    db.update("update employees set manager_id=? where id=?", form.managerId(), id);
    a.audit("Reporting line updated #" + id);
  }

  @DeleteMapping("/admin/erase/{id}")
  void erase(@PathVariable Long id) {
    var e = employees.findForUpdate(id).orElseThrow(() -> new NotFoundException("Unknown employee"));
    if (e.isActive() || id.equals(a.me().employee)) throw new ConflictException(
      "Deactivate this employee first."
    );
    if (
      db.queryForObject(
        "select count(*) from accounts where employee_id=? and authority<>'EMPLOYEE'",
        Integer.class,
        id
      ) > 0
    ) throw new ConflictException("Remove privileged access before deleting an account.");
    db.update("delete from notices where recipient=?", e.getEmail());
    db.update("delete from accounts where employee_id=?", id);
    db.update("delete from employees where id=?", id);
    a.audit("Deleted inactive employee #" + id);
  }

  @GetMapping("/attendance")
  Object attendance() {
    return db.queryForList("select * from punches order by work_day desc");
  }

  @GetMapping("/self/attendance")
  Object mine() {
    return db.queryForList("select * from punches where employee_id=? order by work_day desc", own());
  }

  @PostMapping("/self/punch/{action}")
  void punch(@PathVariable String action) {
    long id = own();
    employees.findForUpdate(id).orElseThrow();
    var p = policy();
    var now = ZonedDateTime.now(ZoneId.of(p.get("zone").toString()));
    var day = now.toLocalDate();
    long time = now.toInstant().toEpochMilli();
    if (action.equals("in")) {
      available(id, day);
      db.update(
        "insert into punches(employee_id,work_day,arrived,late) values(?,?,?,?)",
        id,
        day,
        time,
        now.toLocalTime().isAfter(LocalTime.parse(p.get("cutoff").toString()))
      );
    } else if (
      !action.equals("out") ||
      db.update(
        "update punches set departed=? where employee_id=? and work_day=? and departed is null and arrived<=?",
        time,
        id,
        day,
        time
      ) != 1
    ) throw new ConflictException("No open shift today.");
    a.audit("Clock " + action + " #" + id);
  }

  void available(long id, LocalDate day) {
    if (
      leaves.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        id,
        List.of(LeaveStatus.APPROVED),
        day,
        day
      )
    ) throw new ConflictException("Employee is on approved leave.");
  }

  record Correction(@NotNull LocalDate day, @NotNull LocalTime start, @NotNull LocalTime finish) {}

  @PutMapping("/attendance/{id}")
  void correct(@PathVariable Long id, @Valid @RequestBody Correction c) {
    a.guard(id);
    employees.findForUpdate(id).orElseThrow(() -> new NotFoundException("Unknown employee"));
    available(id, c.day());
    var p = policy();
    var z = ZoneId.of(p.get("zone").toString());
    var start = c.day().atTime(c.start()).atZone(z).toInstant();
    var end = c.day().atTime(c.finish()).atZone(z).toInstant();
    if (!end.isAfter(start) || end.isAfter(Instant.now())) throw new IllegalArgumentException(
      "Enter a completed shift."
    );
    boolean late = c.start().isAfter(LocalTime.parse(p.get("cutoff").toString()));
    if (
      db.queryForObject(
        "select count(*) from punches where employee_id=? and work_day=?",
        Integer.class,
        id,
        c.day()
      ) == 0
    ) db.update(
      "insert into punches(employee_id,work_day,arrived,departed,late) values(?,?,?,?,?)",
      id,
      c.day(),
      start.toEpochMilli(),
      end.toEpochMilli(),
      late
    );
    else db.update(
      "update punches set arrived=?,departed=?,late=? where employee_id=? and work_day=?",
      start.toEpochMilli(),
      end.toEpochMilli(),
      late,
      id,
      c.day()
    );
    a.audit("Attendance corrected #" + id + " " + c.day());
  }
}
