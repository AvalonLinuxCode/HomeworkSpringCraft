package com.eduplatform.vo;

import com.eduplatform.entity.Student;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 学生列表/详情出参。className / username / email 由 SQL 联表填充。
 */
public record StudentVO(Long id, Long userId, String studentNo, String name, String gender,
                        Long classId, String className, Integer enrollmentYear, String phone,
                        BigDecimal totalCredits, String username, String email,
                        OffsetDateTime createdAt) {

    /**
     * 简单映射：班级名与账号字段由调用方查询后传入（无复杂聚合）。
     */
    public static StudentVO from(Student entity, String className, String username, String email) {
        return new StudentVO(entity.getId(), entity.getUserId(), entity.getStudentNo(), entity.getName(),
                entity.getGender(), entity.getClassId(), className, entity.getEnrollmentYear(),
                entity.getPhone(), entity.getTotalCredits(), username, email, entity.getCreatedAt());
    }
}