package com.homework.finance.security;

import com.homework.finance.user.dto.UserDetailsDto;
import com.homework.finance.user.entity.Role;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentUser {

    private UserDetailsDto principal() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserDetailsDto user)) {
            throw new AuthenticationCredentialsNotFoundException("Требуется вход");
        }
        return user;
    }

    public UUID id() {
        return principal().id();
    }

    public UUID departmentId() {
        return principal().departmentId();
    }

    public Role role() {
        return principal().role();
    }
}
