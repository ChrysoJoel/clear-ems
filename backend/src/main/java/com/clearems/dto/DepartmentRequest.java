package com.clearems.dto;

import jakarta.validation.constraints.*;

public record DepartmentRequest(@NotBlank @Size(max = 80) String name) {}
