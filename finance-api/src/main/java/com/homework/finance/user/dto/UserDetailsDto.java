package com.homework.finance.user.dto;

import com.homework.finance.user.entity.Role;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.UUID;

public record UserDetailsDto(UUID id, UUID departmentId, String email, @Nullable String passwordHash, Role role)
        implements UserDetails {

    @Override
    public List<SimpleGrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public @Nullable String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String toString() {
        return "UserDetailsDto[id=" + id + ", role=" + role + "]";
    }
}
