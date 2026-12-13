package com.eduplatform.vo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 学生选课记录出参（含 dropped 历史；score/gradedAt 未录分时为 null）。
 */
public record EnrollmentVO(Long id, Long courseId, String courseTitle, BigDecimal credit,
                           String status, String academicYear, Integer term, String schedule,
                           String instructorName, BigDecimal score, OffsetDateTime gradedAt,
                           OffsetDateTime createdAt) {
}