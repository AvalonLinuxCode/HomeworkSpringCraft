package com.eduplatform.vo;

import java.math.BigDecimal;

/**
 * 教师学年课程均分出参。
 *
 * <p>无成绩课程的 avgScore / maxScore / minScore / passRate 全部为 null（不折成 0，
 * 区分「无数据」与「零分」）；passRate 为 0~100 的百分数。
 */
public record CourseAverageVO(Long courseId, String title, BigDecimal credit,
                              Long enrolledCount, Long gradedCount, BigDecimal avgScore,
                              BigDecimal maxScore, BigDecimal minScore, BigDecimal passRate) {
}