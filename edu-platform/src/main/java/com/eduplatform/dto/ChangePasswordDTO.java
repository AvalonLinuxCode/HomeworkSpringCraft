package com.eduplatform.dto;

/**
 * 修改登录密码入参（管理员 / 教师 / 学员三个入口共用）。
 *
 * <p>演示态无鉴权：userId 由客户端显式携带；服务端只保证改密真实写库与新旧口令校验，
 * 任何日志与响应都不得回显口令或 BCrypt 摘要。
 */
public record ChangePasswordDTO(Long userId, String oldPassword, String newPassword) {
}