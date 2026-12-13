package com.eduplatform.vo;

import java.time.OffsetDateTime;

/**
 * 教师个人中心出参。
 *
 * <p>{@code userId} 为 null 表示该教师暂无登录账号，前端据此提示「改密不可用」。
 */
public record TeacherProfileVO(Long instructorId, String name, String title, String avatar,
                               String description, String username, String email, Long userId,
                               Long courseCount, Long studentCount, OffsetDateTime createdAt) {
}