package com.homework.finance.user.service;

import com.homework.finance.auth.repository.RefreshTokenRepository;
import com.homework.finance.common.error.CommonException;
import com.homework.finance.department.repository.DepartmentRepository;
import com.homework.finance.security.CurrentUser;
import com.homework.finance.user.dto.UserRequest;
import com.homework.finance.user.dto.UserResponse;
import com.homework.finance.user.entity.Role;
import com.homework.finance.user.entity.User;
import com.homework.finance.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
@PreAuthorize("@accessPolicy.canManageUsers()")
public class UserService {

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokens;
    private final CurrentUser currentUser;

    public UserService(UserRepository users, DepartmentRepository departments, PasswordEncoder passwordEncoder,
                       RefreshTokenRepository refreshTokens, CurrentUser currentUser) {
        this.users = users;
        this.departments = departments;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.currentUser = currentUser;
    }

    public UserResponse getById(UUID id) {
        return toResponse(users.findById(id).orElseThrow());
    }

    public Page<UserResponse> list(UUID departmentId, Pageable pageable) {
        Page<User> page = departmentId == null ? users.findAll(pageable)
                : users.findAllByDepartmentId(departmentId, pageable);
        return page.map(this::toResponse);
    }

    public UserResponse create(UserRequest request) {
        if (request.password() == null) {
            throw new CommonException(HttpStatus.BAD_REQUEST);
        }
        User user = new User();
        applyRequest(user, request);
        return toResponse(users.save(user));
    }

    public UserResponse update(UUID id, UserRequest request) {
        User user = users.findById(id).orElseThrow();
        if (id.equals(currentUser.id()) && request.role() != Role.ADMIN) {
            throw new CommonException(HttpStatus.CONFLICT);
        }
        if (request.password() != null || !user.getEmail().equals(request.email())
                || user.getRole() != request.role() || !user.getDepartmentId().equals(request.departmentId())) {
            refreshTokens.deleteAllByUserId(id);
        }
        applyRequest(user, request);
        return toResponse(user);
    }

    private void applyRequest(User user, UserRequest request) {
        departments.findById(request.departmentId()).orElseThrow();
        user.setEmail(request.email());
        user.setDepartmentId(request.departmentId());
        user.setRole(request.role());
        if (request.password() != null) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
    }

    public void delete(UUID id) {
        if (id.equals(currentUser.id())) {
            throw new CommonException(HttpStatus.CONFLICT);
        }
        User user = users.findById(id).orElseThrow();
        refreshTokens.deleteAllByUserId(id);
        users.delete(user);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDepartmentId(), user.getRole());
    }
}
