package com.clearems.dto;

import com.clearems.entity.Employee;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

public record EmployeeResponse(
  Long id,
  String employeeCode,
  String firstName,
  String lastName,
  String email,
  String jobTitle,
  BigDecimal salary,
  LocalDate joiningDate,
  Long departmentId,
  String departmentName,
  boolean active,
  Long managerId,
  String phone
) {
  public static EmployeeResponse from(Employee employee) {
    return new EmployeeResponse(
      employee.getId(),
      String.format(Locale.ROOT, "EMP-%05d", employee.getId()),
      employee.getFirstName(),
      employee.getLastName(),
      employee.getEmail(),
      employee.getJobTitle(),
      employee.getSalary(),
      employee.getJoiningDate(),
      employee.getDepartment().getId(),
      employee.getDepartment().getName(),
      employee.isActive(),
      employee.getManagerId(),
      employee.getPhone()
    );
  }
}
