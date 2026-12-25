package com.homework.finance.account.dto;

import com.homework.finance.account.entity.AccountType;
import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String name,
        UUID departmentId,
        AccountType type,
        String currency,
        BigDecimal balance
) {
}
