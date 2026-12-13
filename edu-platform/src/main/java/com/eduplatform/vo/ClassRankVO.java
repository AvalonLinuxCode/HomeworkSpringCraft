package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 班级均绩排名出参。ranking 由 SQL 窗口函数 RANK() 计算（同分同名次、后续跳号）。
 *
 * <p>只统计 {@code completed 且 score 非空} 的选课；无成绩学生不出现在排名中。
 */
public record ClassRankVO(Long ranking, Long studentId, String studentNo, String name,
                          String className, BigDecimal avgScore, Long courseCount,
                          BigDecimal totalCredits) {
}