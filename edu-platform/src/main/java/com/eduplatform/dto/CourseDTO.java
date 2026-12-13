package com.eduplatform.dto;

/**
 * 课程新增/修改入参。tags 写入 PostgreSQL text[]，details 为 JSONB 字符串。
 *
 * <p>组件顺序与 CourseVO / CourseDetailVO 保持一致（price 之后依次是
 * credit / academicYear / term / schedule），CourseMapper.xml 的 resultMap
 * 必须按同一顺序映射。
 *
 * @implNote 校验集中在 CourseServiceImpl.apply()，与 update() 共用；
 *           credit 为空时归一化为 0，academicYear 为空表示未设置开课学年。
 */
public record CourseDTO(String title, String description, java.math.BigDecimal price,
                        java.math.BigDecimal credit, String academicYear, Integer term,
                        String schedule, Long instructorId, Long categoryId, String coverImage,
                        java.util.List<String> tags, String details) {
}