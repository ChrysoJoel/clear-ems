package com.clearems.exception;

import java.util.LinkedHashMap;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(NotFoundException.class)
  public ProblemDetail notFound(NotFoundException ex) {
    return problem(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  public ProblemDetail conflict(ConflictException ex) {
    return problem(HttpStatus.CONFLICT, ex.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ProblemDetail badRequest(IllegalArgumentException ex) {
    return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler({ DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class })
  public ProblemDetail databaseConflict(Exception ex) {
    return problem(
      HttpStatus.CONFLICT,
      "Record conflicts with existing data or was changed by another user."
    );
  }

  @ExceptionHandler({ MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class })
  public ProblemDetail invalidInput(Exception ex) {
    return problem(HttpStatus.BAD_REQUEST, "Invalid request format or value.");
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail validation(MethodArgumentNotValidException ex) {
    var errors = new LinkedHashMap<String, String>();
    ex.getBindingResult()
      .getFieldErrors()
      .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
    var result = problem(HttpStatus.BAD_REQUEST, "Please correct the highlighted fields.");
    result.setProperty("errors", errors);
    return result;
  }

  private ProblemDetail problem(HttpStatus status, String message) {
    return ProblemDetail.forStatusAndDetail(status, message);
  }
}
