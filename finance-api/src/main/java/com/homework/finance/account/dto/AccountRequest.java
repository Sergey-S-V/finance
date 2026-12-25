package com.homework.finance.account.dto;

import com.homework.finance.account.entity.AccountType;
import jakarta.validation.constraints.*;

import java.util.UUID;

public record AccountRequest(
        @NotBlank String name,
        @NotNull UUID departmentId,
        @NotNull AccountType type,
        @NotNull String currency
) {
}
