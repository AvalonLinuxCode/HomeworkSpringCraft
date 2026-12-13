package com.eduplatform.vo;

/**
 * 演示态候选账号（登录页三身份卡点选）。
 *
 * @param id       身份主体 ID：管理员为 users.id，教师为 instructor.id，学生为 student.id
 * @param userId   登录账号 users.id（改密端点需要）
 * @param name     展示名：教师/学生取档案姓名，管理员取 username
 * @param subtitle 次要说明（如用户名、角色）
 */
public record DemoAccountVO(Long id, Long userId, String name, String subtitle) {
}