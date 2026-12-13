package com.eduplatform.vo;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生成绩册出参（只含 {@code status='completed' 且 score 非空} 的课程）。
 *
 * <p>weightedAverage / simpleAverage 由 SQL 聚合下推；无成绩时为 null。
 * totalCredits 为当前已修总学分（completed 且 score&gt;=60 的课程 credit 之和）。
 */
public record StudentScoreSheetVO(String academicYear, BigDecimal weightedAverage,
                                  BigDecimal simpleAverage, BigDecimal totalCredits,
                                  Integer courseCount, Integer passCount,
                                  List<StudentScoreVO> records) {
}