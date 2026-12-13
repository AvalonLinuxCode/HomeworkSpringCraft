package com.eduplatform.vo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 学生成绩册单行。gradeLevel 由后端按百分制换算：
 * &gt;=90 优秀 / &gt;=80 良好 / &gt;=70 中等 / &gt;=60 及格 / else 不及格。
 */
public record StudentScoreVO(Long courseId, String courseTitle, BigDecimal credit,
                             BigDecimal score, String gradeLevel, Integer term,
                             String academicYear, String instructorName,
                             OffsetDateTime gradedAt) {
}