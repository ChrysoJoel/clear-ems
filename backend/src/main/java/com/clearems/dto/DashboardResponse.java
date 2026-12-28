package com.clearems.dto;

import java.util.List;

public record DashboardResponse(
  long totalEmployees,
  long activeEmployees,
  long departments,
  long pendingLeaves,
  List<DepartmentResponse> departmentStats
) {}
