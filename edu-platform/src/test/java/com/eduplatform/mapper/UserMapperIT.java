package com.eduplatform.mapper;

import com.eduplatform.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ring B：用户账号 Mapper + users 表约束/触发器集成测试。
 *
 * <p>演示口令统一为 {@code 123456}（schema.sql 种子注释与实测值一致）；第一例是
 * 「防占位假哈希」闸门 —— 一旦种子摘要被换成 {@code $2a$10$adminhashplaceholder}
 * 之类的占位串，{@link BCryptPasswordEncoder#matches} 立刻返回 false，本类直接红，
 * 而不是等演示现场改密失败才暴露。
 */
class UserMapperIT extends AbstractMapperIT {

    /** 演示口令：全仓唯一口径（蓝图 §7.5 里出现的其它串是旧值）。 */
    private static final String DEMO_PASSWORD = "123456";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private UserMapper userMapper;

    @Test
    void seedPasswordMatchesDemoPasswordAndIsSixtyChars() {
        User admin = userMapper.selectByUsername("admin");
        assertThat(admin).isNotNull();
        assertThat(admin.getRole()).isEqualTo("admin");
        assertThat(admin.getPassword())
                .hasSize(60)
                .startsWith("$2a$");
        assertThat(passwordEncoder.matches(DEMO_PASSWORD, admin.getPassword())).isTrue();

        // 其余演示账号与 admin 同一口令口径，逐个钉住
        for (String username : List.of("teacher01", "teacher02", "student01", "student02")) {
            User user = userMapper.selectByUsername(username);
            assertThat(user).as("种子账号 %s 应存在", username).isNotNull();
            assertThat(user.getPassword())
                    .as("种子账号 %s 的 BCrypt 摘要", username)
                    .hasSize(60)
                    .startsWith("$2a$");
            assertThat(passwordEncoder.matches(DEMO_PASSWORD, user.getPassword()))
                    .as("种子账号 %s 的摘要应匹配演示口令", username)
                    .isTrue();
        }
    }

    @Test
    void insertUserStoresBcryptDigestReadBackUnchanged() {
        String username = uniqueUsername();
        String digest = passwordEncoder.encode(DEMO_PASSWORD);
        User user = newUser(username, username + "@example.com", "student", digest);

        assertThat(userMapper.insertUser(user)).isEqualTo(1);
        assertThat(user.getId()).isNotNull();

        User loaded = userMapper.selectByUsername(username);
        assertThat(loaded).isNotNull();
        assertThat(loaded.getPassword())
                .isEqualTo(digest)
                .hasSize(60)
                .startsWith("$2a$");
        assertThat(passwordEncoder.matches(DEMO_PASSWORD, loaded.getPassword())).isTrue();

        User byEmail = userMapper.selectByEmail(username + "@example.com");
        assertThat(byEmail).isNotNull();
        assertThat(byEmail.getId()).isEqualTo(user.getId());
    }

    @Test
    void insertUserAcceptsTeacherRoleEnum() {
        String username = uniqueUsername();
        User user = newUser(username, username + "@example.com", "teacher",
                passwordEncoder.encode(DEMO_PASSWORD));

        assertThat(userMapper.insertUser(user)).isEqualTo(1);

        assertThat(userMapper.selectByUsername(username).getRole()).isEqualTo("teacher");
        assertThat(queryString("SELECT role::text FROM users WHERE id = ?", user.getId()))
                .isEqualTo("teacher");
    }

    @Test
    void updatePasswordReturnsOneAndBumpsUpdatedAt() throws InterruptedException {
        User before = userMapper.selectByUsername("teacher01");
        String digest = passwordEncoder.encode("654321");

        Thread.sleep(50);
        assertThat(userMapper.updatePassword(before.getId(), digest)).isEqualTo(1);

        User after = userMapper.selectByUsername("teacher01");
        assertThat(after.getPassword()).isEqualTo(digest);
        assertThat(passwordEncoder.matches("654321", after.getPassword())).isTrue();
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }

    @Test
    void updatePasswordUnknownIdReturnsZero() {
        assertThat(userMapper.updatePassword(233_103L, passwordEncoder.encode(DEMO_PASSWORD))).isZero();
    }

    private User newUser(String username, String email, String role, String password) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private String uniqueUsername() {
        return "it_user_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
