package com.eduplatform.dto;

import com.eduplatform.common.ValidationException;

import java.util.regex.Pattern;

/**
 * 教师学年课程均分查询条件。academicYear 必填且必须是 {@code YYYY-YYYY}。
 */
public record YearlyAvgQuery(Long instructorId, String academicYear) {

    private static final Pattern ACADEMIC_YEAR = Pattern.compile("^\\d{4}-\\d{4}$");

    public YearlyAvgQuery {
        if (academicYear == null || academicYear.isBlank()) {
            throw new ValidationException("必须指定学年");
        }
        academicYear = academicYear.trim();
        if (!ACADEMIC_YEAR.matcher(academicYear).matches()) {
            throw new ValidationException("学年格式应为 2024-2025");
        }
    }
}