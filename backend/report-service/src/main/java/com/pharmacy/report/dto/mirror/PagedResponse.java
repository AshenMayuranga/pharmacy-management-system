package com.pharmacy.report.dto.mirror;

import lombok.Data;

import java.util.List;

/**
 * Generic mirror of Spring's Page JSON envelope returned by downstream services.
 */
@Data
public class PagedResponse<T> {
    private List<T> content;
    private long totalElements;
    private int totalPages;
    private int size;
    private int number;
}
