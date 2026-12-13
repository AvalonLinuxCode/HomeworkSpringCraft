package com.eduplatform.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.OffsetDateTime;

/**
 * 用户表 users 的映射对象：管理员 / 教师 / 学员通过 {@code role} 区分，同一张账号源。
 *
 * <p>{@code role} 是 PostgreSQL 枚举 {@code user_role}，实体侧按 {@code String} 读写；
 * 写入必须走 {@code UserMapper.xml} 的自定义语句并显式 cast（{@code #{role}::user_role}），
 * BaseMapper.insert 直接把 varchar 参数写枚举列会被 PG 拒绝。
 *
 * <p>姓名权威来源分别是 {@code instructor.name} / {@code student.name}，users 不重复存姓名。
 * 时间戳由数据库默认值与触发器维护。
 */
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String email;

    /** admin / teacher / student，数据库侧为 user_role 枚举。 */
    private String role;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String avatar;

    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private OffsetDateTime createdAt;

    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private OffsetDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}