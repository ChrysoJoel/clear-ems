package com.clearems.dto;

import java.util.List;
import org.springframework.data.domain.Page;

// Own pagination contract: the frontend does not depend on Spring's internal Page JSON.
public record PageResponse<T>(List<T> content, int page, int totalPages, long totalElements) {
  public static <T> PageResponse<T> from(Page<T> page) {
    return new PageResponse<>(
      page.getContent(),
      page.getNumber(),
      page.getTotalPages(),
      page.getTotalElements()
    );
  }
}
