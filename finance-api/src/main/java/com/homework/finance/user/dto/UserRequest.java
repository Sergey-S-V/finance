package com.homework.finance.user.dto;

import com.homework.finance.user.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UserRequest(
        @NotBlank @Size(max = 255)
        String email,
        @NotNull UUID departmentId,
        @NotNull Role role,
        String password
) {

    @Override
    public String toString() {
        return "UserRequest[password=***]";
    }
}
