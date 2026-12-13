package com.eduplatform.dto;

/**
 * 单门课程成绩排名查询条件。courseId 由路径变量单独传递，故不在本 record 内。
 *
 * <p>{@code includeUngraded=true} 时未录分学生以 {@code ranking=null} 追加到末尾、不占名次。
 */
public record CourseGradeQuery(Long instructorId, String academicYear, Boolean includeUngraded,
                               Integer pageNum, Integer pageSize) {

    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    public CourseGradeQuery {
        pageNum = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        pageSize = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        pageNum = Math.min(pageNum, Integer.MAX_VALUE / pageSize);
        academicYear = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
    }
}