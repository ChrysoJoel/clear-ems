package com.clearems.service;

import com.clearems.dto.*;
import com.clearems.entity.Employee;
import com.clearems.exception.*;
import com.clearems.repository.EmployeeRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EmployeeService {
    private final EmployeeRepository employees;
    private final DepartmentService departments;
    public EmployeeService(EmployeeRepository employees, DepartmentService departments) {
        this.employees = employees;
        this.departments = departments;
    }
    public PageResponse<EmployeeResponse> list(String search, Long departmentId, Boolean active,
        int page, int size, String sort, String direction) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("Invalid page or size (1-100).");
        if (!Set.of("id", "firstName", "lastName", "joiningDate", "salary").contains(sort))
            throw new IllegalArgumentException("Unsupported sort field.");
        String term = search.trim();
        Long employeeId = null;
        if (term.toUpperCase(Locale.ROOT).matches("EMP-[0-9]+")) {
            try { employeeId = Long.parseLong(term.substring(4)); }
            catch (NumberFormatException ignored) { /* No matching ID */ }
        }
        Sort order = Sort.by(Sort.Direction.fromString(direction), sort);
        if (!sort.equals("id")) order = order.and(Sort.by("id"));
        return PageResponse.from(employees.search(term, employeeId, departmentId, active,
            PageRequest.of(page, size, order)).map(EmployeeResponse::from));
    }
    public EmployeeResponse get(Long id) { return EmployeeResponse.from(find(id)); }
    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        String email = normalizeEmail(request.email());
        if (employees.existsByEmailIgnoreCase(email)) throw new ConflictException("Email already exists.");
        Employee employee = new Employee();
        apply(employee, request, email);
        return EmployeeResponse.from(employees.save(employee));
    }
    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = find(id);
        String email = normalizeEmail(request.email());
        if (employees.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new ConflictException("Email already exists.");
        apply(employee, request, email);
        return EmployeeResponse.from(employee); // JPA dirty checking persists changes at commit.
    }
    @Transactional
    public void deactivate(Long id) { find(id).setActive(false); }
    private Employee find(Long id) {
        return employees.findById(id).orElseThrow(() -> new NotFoundException("Employee not found."));
    }
    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private void apply(Employee employee, EmployeeRequest request, String email) {
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(email);
        employee.setJobTitle(request.jobTitle().trim());
        employee.setSalary(request.salary());
        employee.setJoiningDate(request.joiningDate());
        employee.setDepartment(departments.find(request.departmentId()));
        employee.setActive(request.active());
    }
}
