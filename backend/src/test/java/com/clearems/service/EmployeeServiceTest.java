package com.clearems.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.clearems.dto.EmployeeRequest;
import com.clearems.exception.ConflictException;
import com.clearems.repository.EmployeeRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EmployeeServiceTest {

  @Test
  void duplicateEmailIsRejectedBeforeSaving() {
    var repository = mock(EmployeeRepository.class);
    var departments = mock(DepartmentService.class);
    when(repository.existsByEmailIgnoreCase("test@example.test")).thenReturn(true);
    var service = new EmployeeService(repository, departments);
    var request = new EmployeeRequest(
      "Test",
      "Person",
      "TEST@example.test",
      "Developer",
      BigDecimal.valueOf(50000),
      LocalDate.now(),
      1L,
      true
    );
    assertThrows(ConflictException.class, () -> service.create(request));
    verify(repository, never()).save(any());
  }

  @Test
  void rejectsInvalidPageSize() {
    var service = new EmployeeService(mock(EmployeeRepository.class), mock(DepartmentService.class));
    assertThrows(IllegalArgumentException.class, () -> service.list("", null, null, 0, 101, "id", "asc"));
  }
}
