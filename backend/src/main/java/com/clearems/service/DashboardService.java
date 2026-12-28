package com.clearems.service;

import com.clearems.dto.DashboardResponse;
import com.clearems.entity.LeaveStatus;
import com.clearems.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

  private final EmployeeRepository employees;
  private final DepartmentRepository departments;
  private final LeaveRepository leaves;
  private final DepartmentService departmentService;

  public DashboardService(
    EmployeeRepository employees,
    DepartmentRepository departments,
    LeaveRepository leaves,
    DepartmentService departmentService
  ) {
    this.employees = employees;
    this.departments = departments;
    this.leaves = leaves;
    this.departmentService = departmentService;
  }

  public DashboardResponse statistics() {
    return new DashboardResponse(
      employees.count(),
      employees.countByActiveTrue(),
      departments.count(),
      leaves.countByStatus(LeaveStatus.PENDING),
      departmentService.list()
    );
  }
}
