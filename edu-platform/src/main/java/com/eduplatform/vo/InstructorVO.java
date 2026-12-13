package com.eduplatform.vo;

import com.eduplatform.entity.Instructor;

import java.time.OffsetDateTime;

/**
 * 讲师出参。
 *
 * @implNote 所有字段显式列出，新增实体字段需手动加入 from() 方法，避免反射泄漏。
 */
public record InstructorVO(Long id, Long userId, String name, String avatar, String title,
                           String description, OffsetDateTime createdAt, OffsetDateTime updatedAt) {

    public static InstructorVO from(Instructor entity) {
        return new InstructorVO(entity.getId(), entity.getUserId(), entity.getName(), entity.getAvatar(),
                entity.getTitle(), entity.getDescription(), entity.getCreatedAt(), entity.getUpdatedAt());
    }
}