package com.clearems.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record LeaveForm(
  @NotNull @Positive Long employeeId,
  @NotNull LocalDate startDate,
  @NotNull LocalDate endDate,
  @NotBlank @Size(max = 250) String reason,
  String category
) {}
