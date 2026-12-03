package com.clearems.service;

import com.clearems.dto.*;
import com.clearems.entity.Department;
import com.clearems.exception.*;
import com.clearems.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    public DepartmentService(DepartmentRepository departments, EmployeeRepository employees) {
        this.departments = departments;
        this.employees = employees;
    }
    public List<DepartmentResponse> list() {
        return departments.findAllByOrderByNameAsc().stream().map(this::response).toList();
    }
    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = request.name().trim();
        if (departments.existsByNameIgnoreCase(name)) throw new ConflictException("Department already exists.");
        return response(departments.save(new Department(name)));
    }
    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = find(id);
        String name = request.name().trim();
        if (departments.existsByNameIgnoreCaseAndIdNot(name, id)) throw new ConflictException("Department already exists.");
        department.setName(name);
        return response(department);
    }
    @Transactional
    public void delete(Long id) {
        Department department = find(id);
        if (employees.countByDepartmentId(id) > 0) throw new ConflictException("Transfer all employees before deleting this department.");
        departments.delete(department);
    }
    public Department find(Long id) {
        return departments.findById(id).orElseThrow(() -> new NotFoundException("Department not found."));
    }
    private DepartmentResponse response(Department department) {
        return new DepartmentResponse(department.getId(), department.getName(), employees.countByDepartmentId(department.getId()));
    }
}
