package com.homework.finance.user.dto;

import com.homework.finance.user.entity.Role;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        UUID departmentId,
        Role role
) {
}
