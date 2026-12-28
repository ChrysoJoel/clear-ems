package com.clearems.dto;

import com.clearems.entity.LeaveStatus;
import jakarta.validation.constraints.NotNull;

public record LeaveDecision(
  @NotNull LeaveStatus status,
  @jakarta.validation.constraints.Size(max = 250) String feedback
) {}
