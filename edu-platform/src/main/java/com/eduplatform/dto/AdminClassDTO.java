package com.eduplatform.dto;

/**
 * 行政班级新增/修改入参。校验集中在 Service 层。
 */
public record AdminClassDTO(String name, Integer gradeYear, String major, Long headTeacherId) {
}