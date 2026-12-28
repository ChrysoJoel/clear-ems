package com.clearems.dto;

import com.clearems.entity.LeaveRequest;
import com.clearems.entity.LeaveStatus;
import java.time.LocalDate;

public record LeaveResponse(
  Long id,
  Long employeeId,
  String employeeName,
  LocalDate startDate,
  LocalDate endDate,
  String reason,
  String status,
  String category,
  String feedback
) {
  public static LeaveResponse from(LeaveRequest leave) {
    return new LeaveResponse(
      leave.getId(),
      leave.getEmployee().getId(),
      leave.getEmployee().getFirstName() + " " + leave.getEmployee().getLastName(),
      leave.getStartDate(),
      leave.getEndDate(),
      leave.getReason(),
      leave.cancelled ? "CANCELLED" : leave.getStatus().name(),
      leave.category,
      leave.feedback
    );
  }
}
