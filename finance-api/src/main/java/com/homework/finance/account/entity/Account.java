package com.homework.finance.account.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Formula;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String name;
    private UUID departmentId;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    private String currency;

    @Formula("coalesce((select b.balance from account_balances b where b.account_id = id), 0)")
    private BigDecimal balance = BigDecimal.ZERO;

    public void update(String name, UUID departmentId, AccountType type, String currency) {
        this.name = name;
        this.departmentId = departmentId;
        this.type = type;
        this.currency = currency;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public UUID getDepartmentId() { return departmentId; }
    public AccountType getType() { return type; }
    public String getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
}
