package com.eduplatform.dto;

/**
 * 学生选课入参。学年/学期由服务端从 course 快照拷贝，学生不自造维度。
 */
public record EnrollmentDTO(Long studentId, Long courseId) {
}