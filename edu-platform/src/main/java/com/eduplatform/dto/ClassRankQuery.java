package com.eduplatform.dto;

import com.eduplatform.common.ValidationException;

/**
 * 班级均绩排名查询条件。
 *
 * <p>目标班级二选一：指定 {@code classId}，或置 {@code unassigned=true} 查「未分班」学生组。
 * 两者都为空的查询没有业务含义，构造期直接拒绝。
 */
public record ClassRankQuery(Long instructorId, Long classId, Boolean unassigned,
                             String academicYear, Integer pageNum, Integer pageSize) {

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    public ClassRankQuery {
        pageNum = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        pageSize = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        pageNum = Math.min(pageNum, Integer.MAX_VALUE / pageSize);
        academicYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        if (classId == null && !Boolean.TRUE.equals(unassigned)) {
            throw new ValidationException("必须指定行政班级");
        }
    }
}