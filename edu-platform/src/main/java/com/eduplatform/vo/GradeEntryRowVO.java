package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 教师录分页花名册行。enrollmentId / currentScore 可为 null（尚未产生选课记录或未录分）。
 */
public record GradeEntryRowVO(Long studentId, String studentNo, String name, String className,
                              Long enrollmentId, BigDecimal currentScore,
                              String currentStatus, BigDecimal credit) {
}