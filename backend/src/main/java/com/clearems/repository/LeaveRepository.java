package com.clearems.repository;

import com.clearems.entity.*;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
public interface LeaveRepository extends JpaRepository<LeaveRequest, Long> {
    @EntityGraph(attributePaths = "employee")
    List<LeaveRequest> findAllByOrderByIdDesc();
    long countByStatus(LeaveStatus status);
    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        Long employeeId, Collection<LeaveStatus> statuses, LocalDate end, LocalDate start);
}
