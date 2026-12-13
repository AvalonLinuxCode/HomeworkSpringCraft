package com.eduplatform.dto;

/**
 * 学生新增/修改入参（管理员维护学籍）。
 *
 * <p>{@code username / email / initialPassword} 非空时，Service 在同一事务内创建
 * {@code users(role='student')} 账号并回填 {@code student.user_id}。
 * 校验集中在 Service 层，不散落到 Controller。
 */
public record StudentDTO(String studentNo, String name, String gender, Long classId,
                         Integer enrollmentYear, String phone,
                         String username, String email, String initialPassword) {
}