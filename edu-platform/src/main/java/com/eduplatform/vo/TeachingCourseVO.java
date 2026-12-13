package com.eduplatform.vo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 教师「我的课程」出参，含选课人数、已录分人数与课程均分（无成绩时 avgScore 为 null）。
 */
public record TeachingCourseVO(Long id, String title, BigDecimal credit, String status,
                               String academicYear, Integer term, String schedule,
                               String categoryName, Long enrolledCount, Long gradedCount,
                               BigDecimal avgScore, OffsetDateTime createdAt) {
}