package com.homework.finance.department.service;

import com.homework.finance.department.dto.DepartmentRequest;
import com.homework.finance.department.dto.DepartmentResponse;
import com.homework.finance.department.entity.Department;
import com.homework.finance.department.repository.DepartmentRepository;
import com.homework.finance.security.AccessPolicy;
import com.homework.finance.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departments;
    private final UserRepository users;
    private final AccessPolicy accessPolicy;

    public DepartmentService(DepartmentRepository departments, UserRepository users, AccessPolicy accessPolicy) {
        this.departments = departments;
        this.users = users;
        this.accessPolicy = accessPolicy;
    }

    @PreAuthorize("@accessPolicy.canAccessDepartment(#id)")
    public DepartmentResponse getById(UUID id) {
        return toResponse(departments.findById(id).orElseThrow());
    }

    public Page<DepartmentResponse> list(Pageable pageable) {
        UUID departmentId = accessPolicy.departmentFilter(null);
        Page<Department> page = departmentId == null ? departments.findAll(pageable)
                : departments.findAllById(departmentId, pageable);
        return page.map(this::toResponse);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public DepartmentResponse create(DepartmentRequest request) {
        Department department = new Department();
        applyRequest(department, request);
        return toResponse(departments.save(department));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public DepartmentResponse update(UUID id, DepartmentRequest request) {
        Department department = departments.findById(id).orElseThrow();
        applyRequest(department, request);
        return toResponse(department);
    }

    private void applyRequest(Department department, DepartmentRequest request) {
        if (request.managerId() != null) {
            users.findById(request.managerId()).orElseThrow();
        }
        department.setName(request.name().strip());
        department.setCode(request.code().strip());
        department.setManagerId(request.managerId());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void delete(UUID id) {
        departments.delete(departments.findById(id).orElseThrow());
    }

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(),
                department.getCode(), department.getManagerId());
    }
}
