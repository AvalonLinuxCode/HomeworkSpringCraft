package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.Course;
import com.eduplatform.vo.CourseDetailVO;
import com.eduplatform.vo.CourseVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 课程数据访问。insert/update 走自定义 XML（text[] / jsonb 需要显式处理）。
 */
public interface CourseMapper extends BaseMapper<Course> {

    List<CourseVO> list(@Param("keyword") String keyword, @Param("instructorId") Long instructorId,
                        @Param("categoryId") Long categoryId, @Param("status") String status,
                        @Param("academicYear") String academicYear,
                        @Param("limit") int limit, @Param("offset") int offset);

    long count(@Param("keyword") String keyword, @Param("instructorId") Long instructorId,
               @Param("categoryId") Long categoryId, @Param("status") String status,
               @Param("academicYear") String academicYear);

    CourseDetailVO selectDetailById(@Param("id") Long id);

    List<CourseVO> listByInstructor(@Param("instructorId") Long instructorId, @Param("status") String status);

    int insertCourse(Course course);

    int updateCourse(Course course);

    /** 上架：仅当当前状态不是 published 时写入，返回影响行数（0 表示已是上架态）。 */
    int publishById(@Param("id") Long id);

    /** 下架：仅当当前状态是 published 时改回 draft，返回影响行数（0 表示本就未上架）。 */
    int unpublishById(@Param("id") Long id);

    /**
     * 教师取消开课（T4）：仅本讲师且 published 时置 archived，返回影响行数。
     * 影响行数 0 由 Service 再按归属细分 403 / 400；绝不做物理删除。
     */
    int archiveByIdAndInstructor(@Param("courseId") Long courseId,
                                 @Param("instructorId") Long instructorId);

    long countByInstructorId(@Param("instructorId") Long instructorId);
}
