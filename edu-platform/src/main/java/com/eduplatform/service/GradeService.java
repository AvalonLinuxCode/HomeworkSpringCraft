package com.eduplatform.service;

import com.eduplatform.common.PageResult;
import com.eduplatform.dto.ClassRankQuery;
import com.eduplatform.dto.CourseGradeQuery;
import com.eduplatform.dto.GradeEntryDTO;
import com.eduplatform.dto.TeacherCourseDTO;
import com.eduplatform.dto.TeachingCourseQuery;
import com.eduplatform.dto.YearlyAvgQuery;
import com.eduplatform.vo.ClassRankVO;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.CourseGradeVO;
import com.eduplatform.vo.GradeEntryResultVO;
import com.eduplatform.vo.GradeEntryRowVO;
import com.eduplatform.vo.TeacherProfileVO;
import com.eduplatform.vo.TeachingCourseVO;

import java.util.List;

/**
 * 教师领域服务：个人中心、开设/取消课程、按行政班级排名、课程成绩、学年均分与批量录分。
 *
 * <p>所有 teacher 端点以显式 {@code instructorId} 传递身份（演示态无鉴权），
 * 服务端仍做归属校验：非本人资源抛 {@code ForbiddenException}（403）。
 */
public interface GradeService {

    /** T1 教师个人中心；讲师不存在抛 404。 */
    TeacherProfileVO teacherProfile(Long instructorId);

    /** T2 我的课程（全状态，含 draft/archived）与选课/录分统计。 */
    PageResult<TeachingCourseVO> teachingCourses(TeachingCourseQuery query);

    /** T3 教师开课：强制以本人为归属，落库 status='draft'。 */
    Long createTeachingCourse(TeacherCourseDTO dto);

    /** T4 取消开课：published → archived（守卫下推 SQL），绝不做物理删除。 */
    void cancelTeachingCourse(Long courseId, Long instructorId);

    /** T5 班级均绩排名（含「未分班」组）。 */
    PageResult<ClassRankVO> classRanking(ClassRankQuery query);

    /** T6 单门课程成绩排名；includeUngraded 时未录分学生追加末尾、不占名次。 */
    PageResult<CourseGradeVO> courseGrades(Long courseId, CourseGradeQuery query);

    /** T7 教师学年课程均分（无数据聚合列保持 null）。 */
    List<CourseAverageVO> yearlyAverages(YearlyAvgQuery query);

    /** T8 录分花名册。 */
    List<GradeEntryRowVO> roster(Long courseId, Long instructorId, String academicYear);

    /** T8 批量录分（幂等覆盖）并对受影响学生逐个重算总学分。 */
    GradeEntryResultVO enterGrades(Long courseId, Long instructorId, GradeEntryDTO dto);
}