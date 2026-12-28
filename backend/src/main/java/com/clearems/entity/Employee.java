package com.clearems.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "employees")
public class Employee {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 80)
  private String firstName;

  @Column(nullable = false, length = 80)
  private String lastName;

  @Column(nullable = false, unique = true, length = 160)
  private String email;

  @Column(nullable = false, length = 100)
  private String jobTitle;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal salary;

  @Column(nullable = false)
  private LocalDate joiningDate;

  @Column(nullable = false)
  private boolean active = true;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "department_id", nullable = false)
  private Department department;

  private Long managerId;
  private String phone;

  public Long getManagerId() {
    return managerId;
  }

  public void setManagerId(Long value) {
    managerId = value;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String value) {
    phone = value;
  }

  public Employee() {}

  public Long getId() {
    return id;
  }

  public String getFirstName() {
    return firstName;
  }

  public void setFirstName(String value) {
    firstName = value;
  }

  public String getLastName() {
    return lastName;
  }

  public void setLastName(String value) {
    lastName = value;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String value) {
    email = value;
  }

  public String getJobTitle() {
    return jobTitle;
  }

  public void setJobTitle(String value) {
    jobTitle = value;
  }

  public BigDecimal getSalary() {
    return salary;
  }

  public void setSalary(BigDecimal value) {
    salary = value;
  }

  public LocalDate getJoiningDate() {
    return joiningDate;
  }

  public void setJoiningDate(LocalDate value) {
    joiningDate = value;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean value) {
    active = value;
  }

  public Department getDepartment() {
    return department;
  }

  public void setDepartment(Department value) {
    department = value;
  }
}
