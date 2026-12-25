package com.homework.finance.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(
        @NotBlank(message = "Передайте refresh-токен")
        String refreshToken
) {
}
