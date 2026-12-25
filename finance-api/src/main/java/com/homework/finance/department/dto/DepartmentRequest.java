package com.homework.finance.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record DepartmentRequest(
        @NotBlank @Size(max = 30) String name,
        @NotBlank @Size(max = 30) String code,
        UUID managerId
) {
}
