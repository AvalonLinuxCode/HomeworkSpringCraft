package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 学生选课目录行。enrolled 由 EXISTS（排除 dropped）判定；enrollmentId 为 null 表示未选。
 */
public record CatalogCourseVO(Long courseId, String title, String instructorName,
                              String categoryName, BigDecimal credit, BigDecimal price,
                              String academicYear, Integer term, String schedule,
                              Boolean enrolled, Long enrollmentId) {
}