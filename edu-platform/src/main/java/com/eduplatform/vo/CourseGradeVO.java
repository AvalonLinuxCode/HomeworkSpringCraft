package com.eduplatform.vo;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 单门课程成绩排名出参。
 *
 * <p>{@code includeUngraded=true} 时未录分学生以 {@code ranking=null} 追加末尾、不占名次。
 */
public record CourseGradeVO(Long ranking, Long studentId, String studentNo, String name,
                            String className, BigDecimal score, BigDecimal credit,
                            String status, OffsetDateTime gradedAt) {
}