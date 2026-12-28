package com.clearems.service;

import com.clearems.dto.*;
import com.clearems.entity.*;
import com.clearems.exception.*;
import com.clearems.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LeaveService {

  @org.springframework.beans.factory.annotation.Autowired
  com.clearems.security.Accounts accounts;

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
    if (form.endDate().isBefore(form.startDate())) throw new IllegalArgumentException(
      "End date must be on or after start date."
    );
    // Serialize submissions for the same employee before checking overlapping requests.
    Employee employee = employees
      .findForUpdate(form.employeeId())
      .orElseThrow(() -> new NotFoundException("Employee not found."));
    if (!employee.isActive()) throw new ConflictException("Inactive employees cannot request leave.");
    if (
      leaves.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        employee.getId(),
        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
        form.endDate(),
        form.startDate()
      )
    ) throw new ConflictException("This employee already has an overlapping leave request.");
    String type = form.category() == null ? "Casual" : form.category();
    if (
      !List.of("Casual", "Earned", "Sick").contains(type) ||
      form.startDate().getYear() != form.endDate().getYear()
    ) throw new IllegalArgumentException("Choose a valid category and dates within one year.");
    var request = new LeaveRequest(employee, form.startDate(), form.endDate(), form.reason().trim());
    request.category = type;
    verify(request);
    leaves.save(request);
    accounts.audit("Leave requested #" + request.getId());
    accounts
      .jdbc()
      .update(
        "insert into notices(recipient,body,created) select login,?,? from accounts where authority in ('ADMIN','HR') and enabled=true",
        "Leave request #" + request.getId() + " needs review",
        System.currentTimeMillis()
      );
    return LeaveResponse.from(request);
  }

  void verify(LeaveRequest request) {
    var start = request.getStartDate();
    var end = request.getEndDate();
    var id = request.getEmployee().getId();
    var policy = accounts.jdbc().queryForMap("select casual,sick,earned from policy where id=1");
    int limit = ((Number) policy.get(request.category)).intValue();
    long used = leaves
      .findByEmployeeIdOrderByIdDesc(id)
      .stream()
      .filter(
        l ->
          l.getStatus() == LeaveStatus.APPROVED &&
          l.category.equals(request.category) &&
          l.getStartDate().getYear() == start.getYear()
      )
      .mapToLong(l -> java.time.temporal.ChronoUnit.DAYS.between(l.getStartDate(), l.getEndDate()) + 1)
      .sum();
    if (
      used + java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1 > limit
    ) throw new ConflictException("Insufficient leave balance.");
    if (
      accounts
        .jdbc()
        .queryForObject(
          "select count(*) from punches where employee_id=? and work_day between ? and ?",
          Integer.class,
          id,
          start,
          end
        ) > 0
    ) throw new ConflictException("Attendance already recorded.");
  }

  @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
  public LeaveResponse decide(Long id, LeaveDecision decision) {
    if (decision.status() == LeaveStatus.PENDING) throw new IllegalArgumentException(
      "Choose APPROVED or REJECTED."
    );
    LeaveRequest leave = leaves
      .findById(id)
      .orElseThrow(() -> new NotFoundException("Leave request not found."));
    Long target = leave.getEmployee().getId();
    if (target.equals(accounts.me().employee)) throw new ConflictException(
      "Cannot approve or reject your own leave."
    );
    var employee = employees.findForUpdate(target).orElseThrow();
    if (leave.getStatus() != LeaveStatus.PENDING) throw new ConflictException(
      "Only pending requests can be reviewed."
    );
    if (decision.status() == LeaveStatus.APPROVED) verify(leave);
    else if (decision.feedback() == null || decision.feedback().isBlank()) throw new IllegalArgumentException(
      "Give a rejection reason."
    );
    leave.feedback = decision.feedback();
    leave.setStatus(decision.status());
    accounts.notifyUser(employee.getEmail(), "Leave #" + id + " · " + decision.status());
    accounts.audit("Leave #" + id + " " + decision.status());
    return LeaveResponse.from(leave);
  }

  @Transactional
  public void cancel(Long id) {
    var leave = leaves.findById(id).orElseThrow(() -> new NotFoundException("Request not found."));
    if (
      !leave.getEmployee().getId().equals(accounts.me().employee) || leave.getStatus() != LeaveStatus.PENDING
    ) throw new ConflictException("Only your own pending requests can be cancelled.");
    leave.cancelled = true;
    leave.setStatus(LeaveStatus.REJECTED);
    accounts.audit("Cancelled leave #" + id);
  }
}
