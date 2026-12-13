package com.eduplatform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * BCrypt 口令摘要工具 Bean。
 *
 * <p>项目只引入 {@code spring-security-crypto} 作为纯工具库，<b>没有</b>引入
 * {@code spring-boot-starter-security}；因此本 Bean 不会触发任何安全过滤器链装配，
 * 也不会启用鉴权。只有引入 starter-security 时，容器才会把本 Bean 纳入
 * Security 过滤链配置。
 *
 * <p>演示态登录不校验口令，「修改登录密码」是唯一真正读写 BCrypt 摘要的路径。
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}