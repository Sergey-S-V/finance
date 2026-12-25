package com.homework.finance.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record LoginRequest(
        @NotBlank(message = "Введите логин или email")
        @Size(max = 255, message = "Логин не должен превышать 255 символов")
        String email,
        @NotBlank(message = "Введите пароль")
        String password
) {
    @AssertTrue(message = "Пароль не должен превышать 72 байта в UTF-8")
    public boolean isPasswordLengthValid() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "LoginRequest[password=***]";
    }
}
