package com.eduplatform.dto;

import com.eduplatform.common.ValidationException;

/**
 * 学生选课记录查询条件。status 走白名单（含 dropped，保留历史）。
 */
public record EnrollmentQuery(Long studentId, String academicYear, String status,
                              Integer pageNum, Integer pageSize) {

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    public EnrollmentQuery {
        pageNum = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        pageSize = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        pageNum = Math.min(pageNum, Integer.MAX_VALUE / pageSize);
        academicYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        status = (status == null || status.isBlank()) ? null : status.trim();
        if (status != null && !status.equals("enrolled") && !status.equals("completed")
                && !status.equals("dropped")) {
            throw new ValidationException("选课状态只能是 enrolled / completed / dropped");
        }
    }
}