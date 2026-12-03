package com.clearems.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeRequest(
    @NotBlank @Size(max = 80) String firstName,
    @NotBlank @Size(max = 80) String lastName,
    @NotBlank @Email @Size(max = 160) String email,
    @NotBlank @Size(max = 100) String jobTitle,
    @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal salary,
    @NotNull @PastOrPresent LocalDate joiningDate,
    @NotNull @Positive Long departmentId,
    @NotNull Boolean active
) {}
