package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.CourseEnrollment;
import com.eduplatform.vo.CatalogCourseVO;
import com.eduplatform.vo.ClassRankVO;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.CourseGradeVO;
import com.eduplatform.vo.EnrollmentVO;
import com.eduplatform.vo.GradeEntryRowVO;
import com.eduplatform.vo.StudentScoreVO;
import com.eduplatform.vo.TeachingCourseVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 选课与成绩数据访问。所有排名/聚合 SQL 全下推，Java 侧不排序不求和。
 *
 * <p>SQL 落盘纪律（由实现 agent 在 XML 中执行）：
 * <ul>
 *   <li>record VO 一律 {@code <resultMap><constructor>}；单值回列才用 resultType。</li>
 *   <li>枚举写入 cast（{@code #{status}::enrollment_status}），枚举读出 {@code status::text}。</li>
 *   <li>窗口函数在子查询内算完，外层 {@code ORDER BY ranking, student_id ASC} 再 LIMIT/OFFSET。</li>
 *   <li>排名别名用 {@code ranking}（不用 rank）；数值聚合 {@code ::DECIMAL(5,2)}。</li>
 * </ul>
 */
public interface CourseEnrollmentMapper extends BaseMapper<CourseEnrollment> {

    // ---------- 学生域：选课记录 ----------

    /** 学生选课记录（含 dropped 历史）。 */
    List<EnrollmentVO> selectEnrollments(@Param("studentId") Long studentId,
                                         @Param("academicYear") String academicYear,
                                         @Param("status") String status,
                                         @Param("limit") int limit,
                                         @Param("offset") int offset);

    /** 选课记录总数，条件与 {@link #selectEnrollments} 一致。 */
    long countEnrollments(@Param("studentId") Long studentId,
                          @Param("academicYear") String academicYear,
                          @Param("status") String status);

    // ---------- 学生域：选课目录 ----------

    /** 可选课程目录（服务端强制 published；enrolled 用 EXISTS 排除 dropped）。 */
    List<CatalogCourseVO> selectCourseCatalog(@Param("studentId") Long studentId,
                                              @Param("keyword") String keyword,
                                              @Param("categoryId") Long categoryId,
                                              @Param("limit") int limit,
                                              @Param("offset") int offset);

    /** 选课目录总数。 */
    long countCourseCatalog(@Param("studentId") Long studentId,
                            @Param("keyword") String keyword,
                            @Param("categoryId") Long categoryId);

    // ---------- 选课写入 ----------

    /** 已存在 enrolled / completed 记录数（重复选课守卫）。 */
    long countActiveByStudentAndCourse(@Param("studentId") Long studentId,
                                       @Param("courseId") Long courseId);

    /** 插入选课记录（status 显式 cast，学年/学期由 Service 从 course 快照写入）。 */
    int insertEnrollment(CourseEnrollment enrollment);

    /** 复活历史 dropped 记录为 enrolled（同一业务键唯一约束下不可重复插入）。 */
    int reviveEnrollment(@Param("studentId") Long studentId,
                         @Param("courseId") Long courseId,
                         @Param("academicYear") String academicYear,
                         @Param("term") Integer term);

    // ---------- 退选与删除守卫 ----------

    /** 退选守卫 UPDATE：仅本人、enrolled 且 score IS NULL 时置 dropped，返回影响行数。 */
    int dropGuard(@Param("enrollmentId") Long enrollmentId,
                  @Param("studentId") Long studentId);

    /** 课程下选课记录数（删除课程守卫）。 */
    long countByCourseId(@Param("courseId") Long courseId);

    /** 学生下选课/成绩记录数（删除学生守卫）。 */
    long countActiveEnrollments(@Param("studentId") Long studentId);

    /** 教师名下已录分记录数（删除教师守卫：删教师会 SET NULL 掉评分审计，故先拦截）。 */
    long countGradedByInstructor(@Param("instructorId") Long instructorId);

    // ---------- 排名与统计（教师域） ----------

    /** 班级均绩排名：RANK() 同分同名次，外层分页。 */
    List<ClassRankVO> classRanking(@Param("classId") Long classId,
                                   @Param("unassigned") Boolean unassigned,
                                   @Param("academicYear") String academicYear,
                                   @Param("limit") int limit,
                                   @Param("offset") int offset);

    /** 班级均绩排名总数（相同 WHERE + GROUP BY 包一层 COUNT）。 */
    long classRankingCount(@Param("classId") Long classId,
                           @Param("unassigned") Boolean unassigned,
                           @Param("academicYear") String academicYear);

    /** 单门课程成绩排名；includeUngraded 时未录分学生 ranking=null 追加末尾。 */
    List<CourseGradeVO> singleCourseRanking(@Param("courseId") Long courseId,
                                            @Param("academicYear") String academicYear,
                                            @Param("includeUngraded") Boolean includeUngraded,
                                            @Param("limit") int limit,
                                            @Param("offset") int offset);

    /** 单门课程成绩排名总数。 */
    long singleCourseRankingCount(@Param("courseId") Long courseId,
                                  @Param("academicYear") String academicYear,
                                  @Param("includeUngraded") Boolean includeUngraded);

    /** 教师学年课程均分（AVG/MAX/MIN/COUNT + 及格率；无成绩列保持 null）。 */
    List<CourseAverageVO> teacherCourseAverages(@Param("instructorId") Long instructorId,
                                                @Param("academicYear") String academicYear,
                                                @Param("passScore") BigDecimal passScore);

    /** 教师「我的课程」：全状态 + 选课/录分人数与课程均分。 */
    List<TeachingCourseVO> selectTeachingCourses(@Param("instructorId") Long instructorId,
                                                 @Param("status") String status,
                                                 @Param("limit") int limit,
                                                 @Param("offset") int offset);

    /** 教师「我的课程」总数。 */
    long countTeachingCourses(@Param("instructorId") Long instructorId,
                              @Param("status") String status);

    /** 录分页花名册（当前选课学生 + 现有成绩）。 */
    List<GradeEntryRowVO> roster(@Param("courseId") Long courseId,
                                 @Param("academicYear") String academicYear);

    /**
     * 批量录分幂等写入：ON CONFLICT (student_id, course_id, academic_year, term)
     * DO UPDATE SET score/status/graded_by/graded_at。
     */
    int upsertGrade(@Param("studentId") Long studentId,
                    @Param("courseId") Long courseId,
                    @Param("academicYear") String academicYear,
                    @Param("term") Integer term,
                    @Param("score") BigDecimal score,
                    @Param("gradedBy") Long gradedBy);

    // ---------- 学生成绩册 ----------

    /** 成绩册明细行（只含 completed 且 score 非空）。 */
    List<StudentScoreVO> studentScoreSheet(@Param("studentId") Long studentId,
                                           @Param("academicYear") String academicYear);

    /** 加权平均：SUM(score*credit)/NULLIF(SUM(credit),0)，无成绩或总学分为 0 时返回 null。 */
    BigDecimal selectWeightedAverage(@Param("studentId") Long studentId,
                                     @Param("academicYear") String academicYear);

    /** 简单平均：AVG(score)，无成绩时返回 null。 */
    BigDecimal selectSimpleAverage(@Param("studentId") Long studentId,
                                   @Param("academicYear") String academicYear);

    // ---------- 演示支撑 ----------

    /** 学年下拉（course_enrollment ∪ course 的非空 academic_year，倒序）。 */
    List<String> selectDistinctAcademicYears();
}