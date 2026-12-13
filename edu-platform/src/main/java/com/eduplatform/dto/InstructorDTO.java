package com.eduplatform.dto;

/**
 * 讲师新增/修改入参。
 *
 * <p>{@code username / email / initialPassword} 为可选账号字段：非空时由 Service 在同一事务
 * 创建 {@code users(role='teacher')} 并回填 {@code instructor.user_id}；更新只同步 email，
 * 绝不含 password。三个字段全空时仅维护讲师档案。
 *
 * @implNote 不加 Bean Validation 注解：校验逻辑集中在 Service 层 apply()，
 *           与 update() 共用同一份校验代码，避免 DTO 与 Service 校验不一致。
 *           若未来引入 Controller 层 @Valid，可在此处添加注解并删除 apply() 中的重复校验。
 */
public record InstructorDTO(String name, String avatar, String title, String description,
                            String username, String email, String initialPassword) {
}
