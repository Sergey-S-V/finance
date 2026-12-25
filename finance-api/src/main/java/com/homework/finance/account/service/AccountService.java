package com.homework.finance.account.service;

import com.homework.finance.account.dto.AccountRequest;
import com.homework.finance.account.dto.AccountResponse;
import com.homework.finance.account.entity.Account;
import com.homework.finance.account.repository.AccountRepository;
import com.homework.finance.department.repository.DepartmentRepository;
import com.homework.finance.security.AccessPolicy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional
public class AccountService {

    private final AccountRepository accounts;
    private final DepartmentRepository departments;
    private final AccessPolicy accessPolicy;

    public AccountService(AccountRepository accounts, DepartmentRepository departments, AccessPolicy accessPolicy) {
        this.accounts = accounts;
        this.departments = departments;
        this.accessPolicy = accessPolicy;
    }

    public AccountResponse getById(UUID id) {
        return toResponse(getAccessibleAccount(id));
    }

    public BigDecimal balance(UUID id) {
        return getAccessibleAccount(id).getBalance();
    }

    private Account getAccessibleAccount(UUID id) {
        Account account = accounts.findById(id).orElseThrow();
        if (!accessPolicy.canAccessDepartment(account.getDepartmentId())) {
            throw new AccessDeniedException("Нет доступа к счёту");
        }
        return account;
    }

    public Page<AccountResponse> list(UUID departmentId, Pageable pageable) {
        UUID allowedDepartmentId = accessPolicy.departmentFilter(departmentId);
        Page<Account> page = allowedDepartmentId == null ? accounts.findAll(pageable)
                : accounts.findAllByDepartmentId(allowedDepartmentId, pageable);
        return page.map(this::toResponse);
    }

    @PreAuthorize("@accessPolicy.canManageAccounts()")
    public AccountResponse create(AccountRequest request) {
        Account account = new Account();
        applyRequest(account, request);
        return toResponse(accounts.save(account));
    }

    @PreAuthorize("@accessPolicy.canManageAccounts()")
    public AccountResponse update(UUID id, AccountRequest request) {
        Account account = getAccessibleAccount(id);
        applyRequest(account, request);
        return toResponse(account);
    }

    private void applyRequest(Account account, AccountRequest request) {
        departments.findById(request.departmentId()).orElseThrow();
        account.update(request.name().strip(), request.departmentId(), request.type(), request.currency());
    }

    @PreAuthorize("@accessPolicy.canManageAccounts()")
    public void delete(UUID id) {
        accounts.delete(getAccessibleAccount(id));
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(account.getId(), account.getName(), account.getDepartmentId(),
                account.getType(), account.getCurrency(), account.getBalance());
    }
}
