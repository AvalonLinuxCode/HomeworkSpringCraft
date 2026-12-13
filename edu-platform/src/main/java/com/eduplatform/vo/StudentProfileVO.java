package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 学生个人中心出参。
 *
 * <p>enrolledCount / completedCount / avgScore 为聚合列（SQL 下推），无数据时
 * avgScore 为 null（不折成 0，区分「无成绩」与「零分」）。
 */
public record StudentProfileVO(Long studentId, String studentNo, String name, String gender,
                               String className, Integer enrollmentYear, String phone,
                               String username, String email, Long userId,
                               BigDecimal totalCredits, Long enrolledCount, Long completedCount,
                               BigDecimal avgScore) {
}