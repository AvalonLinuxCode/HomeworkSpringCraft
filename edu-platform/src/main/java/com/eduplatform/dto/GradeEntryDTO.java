package com.eduplatform.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 批量录分入参（按课程 + 学年 + 学期整批提交）。
 *
 * <p>重复录入幂等覆盖：落库走 {@code ON CONFLICT (student_id, course_id, academic_year, term)
 * DO UPDATE}，同一学生同一课程同一学年学期只有一条记录。
 */
public record GradeEntryDTO(String academicYear, Integer term, List<Item> items) {

    /**
     * 单条成绩。score 为百分制，允许 0；null 表示未录分，由 Service 拒绝。
     */
    public record Item(Long studentId, BigDecimal score) {
    }
}