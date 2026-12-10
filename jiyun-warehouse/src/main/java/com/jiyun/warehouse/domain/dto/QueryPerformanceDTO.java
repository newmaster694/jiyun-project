package com.jiyun.warehouse.domain.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record QueryPerformanceDTO(Long userId,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate beginDate,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
}
