package com.clearems.service;

import com.clearems.dto.*;
import com.clearems.entity.*;
import com.clearems.exception.*;
import com.clearems.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LeaveService {
    private final LeaveRepository leaves;
    private final EmployeeRepository employees;
    public LeaveService(LeaveRepository leaves, EmployeeRepository employees) {
        this.leaves = leaves;
        this.employees = employees;
    }
    public List<LeaveResponse> list() {
        return leaves.findAllByOrderByIdDesc().stream().map(LeaveResponse::from).toList();
    }
    @Transactional
    public LeaveResponse create(LeaveForm form) {
        if (form.endDate().isBefore(form.startDate())) throw new IllegalArgumentException("End date must be on or after start date.");
        // Serialize submissions for the same employee before checking overlapping requests.
        Employee employee = employees.findForUpdate(form.employeeId())
            .orElseThrow(() -> new NotFoundException("Employee not found."));
        if (!employee.isActive()) throw new ConflictException("Inactive employees cannot request leave.");
        if (leaves.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            employee.getId(), List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED), form.endDate(), form.startDate()))
            throw new ConflictException("This employee already has an overlapping leave request.");
        return LeaveResponse.from(leaves.save(new LeaveRequest(employee, form.startDate(), form.endDate(), form.reason().trim())));
    }
    @Transactional
    public LeaveResponse decide(Long id, LeaveDecision decision) {
        if (decision.status() == LeaveStatus.PENDING) throw new IllegalArgumentException("Choose APPROVED or REJECTED.");
        LeaveRequest leave = leaves.findById(id).orElseThrow(() -> new NotFoundException("Leave request not found."));
        if (leave.getStatus() != LeaveStatus.PENDING) throw new ConflictException("Only pending requests can be reviewed.");
        leave.setStatus(decision.status());
        return LeaveResponse.from(leave);
    }
}
