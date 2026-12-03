package com.clearems.dto;

import org.springframework.data.domain.Page;
import java.util.List;
// Own pagination contract: the frontend does not depend on Spring's internal Page JSON.
public record PageResponse<T>(List<T> content, int page, int totalPages, long totalElements) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }
}
