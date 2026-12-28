package com.clearems.controller;

import com.clearems.dto.EmployeeRequest;
import com.clearems.security.Accounts;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees/import")
public class EmployeeImport {

  private final JdbcTemplate db;
  private final Accounts accounts;
  private final Validator validator;

  EmployeeImport(JdbcTemplate db, Accounts accounts, Validator validator) {
    this.db = db;
    this.accounts = accounts;
    this.validator = validator;
  }

  public record Row(
    String firstName,
    String lastName,
    String email,
    String department,
    String jobTitle,
    String salary,
    String joiningDate,
    String status
  ) {}

  public record Batch(@NotNull @Size(min = 1, max = 1000) List<@NotNull Row> rows) {}

  public record Result(List<List<String>> errors, int created) {}

  private static String clean(String value) {
    return value == null ? "" : value.strip();
  }

  private static String key(String value) {
    return clean(value).toLowerCase(Locale.ROOT);
  }

  @GetMapping("/history")
  public Object history() {
    return db.queryForList(
      "select id,actor,happened,action_name from events where action_name like 'Employee import: %' order by id desc limit 30"
    );
  }

  @PostMapping("/preview")
  @Transactional(readOnly = true)
  public Result preview(@Valid @RequestBody Batch batch) {
    return process(batch.rows(), false);
  }

  @PostMapping
  @Transactional
  public Result save(@Valid @RequestBody Batch batch) {
    return process(batch.rows(), true);
  }

  private Result process(List<Row> rows, boolean commit) {
    Map<String, Long> teams = new HashMap<>();
    db.query("select id,name from departments", r -> {
      String team = key(r.getString("name"));
      teams.merge(team, r.getLong("id"), (a, b) -> -1L);
    });
    Map<String, Integer> frequencies = new HashMap<>();
    for (Row row : rows) frequencies.merge(key(row.email()), 1, Integer::sum);
    Set<String> existing = new HashSet<>(
      new NamedParameterJdbcTemplate(db).queryForList(
        "select lower(email) from employees where lower(email) in (:emails) union select lower(login) from accounts where lower(login) in (:emails)",
        Map.of("emails", frequencies.keySet()),
        String.class
      )
    );
    List<EmployeeRequest> valid = new ArrayList<>();
    List<List<String>> errors = new ArrayList<>();
    for (Row row : rows) {
      List<String> issues = new ArrayList<>();
      String email = key(row.email());
      if (!email.isBlank() && frequencies.get(email) > 1) issues.add("Duplicate email in batch");
      if (existing.contains(email)) issues.add("Email already registered");
      Long team = teams.get(key(row.department()));
      if (team == null || team < 1) issues.add("Use an existing, unambiguous department");
      BigDecimal salary = null;
      if (clean(row.salary()).matches("[0-9]{1,10}(\\.[0-9]{1,2})?")) salary = new BigDecimal(
        clean(row.salary())
      );
      else issues.add("Salary must be nonnegative with up to two decimals");
      LocalDate day = null;
      try {
        day = LocalDate.parse(clean(row.joiningDate()));
      } catch (DateTimeParseException ex) {
        issues.add("Use a valid YYYY-MM-DD date");
      }
      String status = key(row.status());
      if (!Set.of("active", "inactive").contains(status)) issues.add("Status must be Active or Inactive");
      var employee = new EmployeeRequest(
        clean(row.firstName()),
        clean(row.lastName()),
        email,
        clean(row.jobTitle()),
        salary,
        day,
        team,
        status.equals("active")
      );
      for (var violation : validator.validate(employee)) {
        String field = violation.getPropertyPath().toString();
        if (field.equals("departmentId") || violation.getInvalidValue() == null) continue;
        issues.add(field + " " + violation.getMessage());
      }
      if (issues.isEmpty()) valid.add(employee);
      errors.add(issues);
    }
    if (!commit || valid.size() != rows.size()) return new Result(errors, 0);
    // Let the database allocate employee IDs and enforce unique keys at commit.
    db.batchUpdate(
      "insert into employees(first_name,last_name,email,department_id,job_title,salary,joining_date,active) values(?,?,?,?,?,?,?,?)",
      valid,
      100,
      (p, e) -> {
        p.setString(1, e.firstName());
        p.setString(2, e.lastName());
        p.setString(3, e.email());
        p.setLong(4, e.departmentId());
        p.setString(5, e.jobTitle());
        p.setBigDecimal(6, e.salary());
        p.setObject(7, e.joiningDate());
        p.setBoolean(8, e.active());
      }
    );
    // Unactivated accounts have no password. Administrators distribute one-time links.
    db.batchUpdate(
      "insert into accounts(login,employee_id,enabled,authority) select email,id,active,'EMPLOYEE' from employees where email=?",
      valid,
      100,
      (p, e) -> p.setString(1, e.email())
    );
    accounts.audit("Employee import: " + valid.size() + " created");
    return new Result(errors, valid.size());
  }
}
