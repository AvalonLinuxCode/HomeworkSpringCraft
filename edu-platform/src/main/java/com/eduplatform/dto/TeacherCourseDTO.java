package com.eduplatform.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 教师开课入参。服务端强制以 {@code instructorId} 为唯一归属，落库状态固定为 draft。
 *
 * <p>{@code credit / academicYear / term} 必填（贴合「按课程表信息开设课程」）；
 * 学年/学期由课程自身持有，学生选课时再快照进选课记录。
 */
public record TeacherCourseDTO(Long instructorId, String title, String description,
                               BigDecimal price, BigDecimal credit, String academicYear,
                               Integer term, String schedule, Long categoryId,
                               String coverImage, List<String> tags, String details) {
}