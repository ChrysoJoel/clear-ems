package com.clearems.repository;

import com.clearems.entity.*;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface LeaveRepository extends JpaRepository<LeaveRequest, Long> {
  @EntityGraph(attributePaths = "employee")
  List<LeaveRequest> findAllByOrderByIdDesc();

  @EntityGraph(attributePaths = "employee")
  List<LeaveRequest> findByEmployeeIdOrderByIdDesc(Long employeeId);

  long countByStatus(LeaveStatus status);
  boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
    Long employeeId,
    Collection<LeaveStatus> statuses,
    LocalDate end,
    LocalDate start
  );
}
