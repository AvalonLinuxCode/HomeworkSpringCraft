package com.eduplatform.dto;

import com.eduplatform.common.ValidationException;

/**
 * 教师「我的课程」查询条件：全状态（draft / published / archived），区别于前台只返回 published。
 */
public record TeachingCourseQuery(Long instructorId, String status, Integer pageNum, Integer pageSize) {

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    public TeachingCourseQuery {
        pageNum = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        pageSize = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        pageNum = Math.min(pageNum, Integer.MAX_VALUE / pageSize);
        status = (status == null || status.isBlank()) ? null : status.trim();
        if (status != null && !status.equals("draft") && !status.equals("published")
                && !status.equals("archived")) {
            throw new ValidationException("课程状态只能是 draft / published / archived");
        }
    }
}