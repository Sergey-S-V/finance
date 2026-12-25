package com.homework.finance.security;

import com.homework.finance.user.entity.Role;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessPolicyTest {

    @Test
    void financialManagerAndAuditorHaveDifferentPermissions() {
        CurrentUser currentUser = mock(CurrentUser.class);
        AccessPolicy policy = new AccessPolicy(currentUser);
        UUID transactionId = UUID.randomUUID();

        when(currentUser.role()).thenReturn(Role.FINANCE_MANAGER);
        assertTrue(policy.canManageAccounts());
        assertTrue(policy.canReverse(transactionId));
        assertFalse(policy.canReadAudit());

        when(currentUser.role()).thenReturn(Role.AUDITOR);
        assertTrue(policy.canReadAudit());
        assertFalse(policy.canReverse(transactionId));
        assertFalse(policy.canManageAccounts());

        when(currentUser.role()).thenReturn(Role.ACCOUNTANT);
        assertFalse(policy.canManageUsers());
        assertFalse(policy.canManageAccounts());
        assertFalse(policy.canReadAudit());
    }
}
