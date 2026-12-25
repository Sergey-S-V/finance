package com.homework.finance.department.dto;

import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        String name,
        String code,
        UUID managerId
) {
}
