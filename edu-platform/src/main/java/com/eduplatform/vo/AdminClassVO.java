package com.eduplatform.vo;

import com.eduplatform.entity.AdminClass;

/**
 * 行政班级出参。headTeacherName 与 studentCount 由 SQL 联表/聚合填充。
 */
public record AdminClassVO(Long id, String name, Integer gradeYear, String major,
                           Long headTeacherId, String headTeacherName, Long studentCount) {

    /**
     * 简单映射：班主任姓名与学生数由调用方查询后传入（无复杂聚合）。
     */
    public static AdminClassVO from(AdminClass entity, String headTeacherName, Long studentCount) {
        return new AdminClassVO(entity.getId(), entity.getName(), entity.getGradeYear(),
                entity.getMajor(), entity.getHeadTeacherId(), headTeacherName, studentCount);
    }
}