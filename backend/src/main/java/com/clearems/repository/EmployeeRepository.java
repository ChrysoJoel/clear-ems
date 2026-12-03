package com.clearems.repository;

import com.clearems.entity.Employee;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    long countByActiveTrue();
    long countByDepartmentId(Long departmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "department")
    @Query("""
        select e from Employee e where
        (:search = '' or lower(concat(e.firstName, ' ', e.lastName)) like lower(concat('%', :search, '%'))
         or lower(e.email) like lower(concat('%', :search, '%'))
         or (:employeeId is not null and e.id = :employeeId))
        and (:departmentId is null or e.department.id = :departmentId)
        and (:active is null or e.active = :active)
        """)
    Page<Employee> search(@Param("search") String search, @Param("employeeId") Long employeeId,
        @Param("departmentId") Long departmentId, @Param("active") Boolean active, Pageable pageable);
}
