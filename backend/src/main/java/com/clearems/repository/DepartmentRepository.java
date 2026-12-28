package com.clearems.repository;

import com.clearems.entity.Department;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
  @org.springframework.data.jpa.repository.Query(
    "select new com.clearems.dto.DepartmentResponse(d.id,d.name,count(e.id)) from Department d left join Employee e on e.department=d group by d.id,d.name order by d.name"
  )
  List<com.clearems.dto.DepartmentResponse> summaries();

  boolean existsByNameIgnoreCase(String name);
  boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
  List<Department> findAllByOrderByNameAsc();
}
