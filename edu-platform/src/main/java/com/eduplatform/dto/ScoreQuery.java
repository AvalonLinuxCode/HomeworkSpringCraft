package com.eduplatform.dto;

/**
 * 学生成绩册查询条件。academicYear 为空表示全部学年。
 */
public record ScoreQuery(Long studentId, String academicYear) {

    public ScoreQuery {
        academicYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
    }
}