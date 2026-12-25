package com.homework.finance.security;

import com.homework.finance.user.entity.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AccessPolicy {

    private final CurrentUser currentUser;

    public AccessPolicy(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    public boolean canAccessDepartment(UUID departmentId) {
        return currentUser.role() != Role.EMPLOYEE || currentUser.departmentId().equals(departmentId);
    }

    public UUID departmentFilter(UUID requestedDepartmentId) {
        if (requestedDepartmentId != null && !canAccessDepartment(requestedDepartmentId)) {
            throw new AccessDeniedException("Нет доступа к подразделению");
        }
        return currentUser.role() == Role.EMPLOYEE ? currentUser.departmentId() : requestedDepartmentId;
    }

    public boolean canManageUsers() {
        return currentUser.role() == Role.ADMIN;
    }

    public boolean canManageAccounts() {
        return currentUser.role() == Role.ADMIN || currentUser.role() == Role.FINANCE_MANAGER;
    }

    public boolean canReverse(UUID transactionId) {
        return transactionId != null && canManageAccounts();
    }

    public boolean canReadAudit() {
        return currentUser.role() == Role.AUDITOR || currentUser.role() == Role.ADMIN;
    }
}
