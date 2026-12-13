package com.eduplatform.mapper;

import com.eduplatform.entity.AdminClass;
import com.eduplatform.entity.CourseEnrollment;
import com.eduplatform.vo.ClassRankVO;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.CourseGradeVO;
import com.eduplatform.vo.StudentProfileVO;
import com.eduplatform.vo.TeachingCourseVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Ring B：选课 / 成绩 / 排名 / 统计的真实 PostgreSQL 集成测试。
 *
 * <p>这里专门覆盖 Ring A 的 Mockito 永远证不了的东西：唯一键、CHECK、RANK 并列跳号、
 * 窗口函数稳定序、加权平均的 NULLIF 除零保护、及格线临界与 total_credits 全量重算。
 *
 * <p>断言纪律：全部按业务键（username / title / 分数 / 状态 / class_id IS NULL）定位种子行，
 * 不裸数「全表总数」；{@link BigDecimal} 一律 {@code isEqualByComparingTo}，不用 isEqualTo。
 * 本类继承 {@link AbstractMapperIT}，每例重放 schema.sql，**严禁**加 {@code @Transactional}
 * （updated_at 触发器与 graded_at 前进依赖真实提交）。
 */
class CourseEnrollmentMapperIT extends AbstractMapperIT {

    private static final String YEAR_2024 = "2024-2025";
    private static final String YEAR_2023 = "2023-2024";
    private static final String SPRING_TITLE = "Spring Boot 从入门到精通";
    private static final String VUE_TITLE = "Vue 3 实战教程";
    private static final BigDecimal PASS_SCORE = new BigDecimal("60");

    @Autowired
    private CourseEnrollmentMapper courseEnrollmentMapper;

    @Autowired
    private StudentMapper studentMapper;

    @Autowired
    private AdminClassMapper adminClassMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Test
    void duplicateEnrollmentRejectedButDifferentTermAccepted() {
        long student = seedStudentId("student01");
        long course = courseId(SPRING_TITLE);

        CourseEnrollment duplicate = newEnrollment(student, course, YEAR_2024, 1, "enrolled");
        assertThatThrownBy(() -> courseEnrollmentMapper.insertEnrollment(duplicate))
                .as("uk_enrollment 应拒绝同 (student, course, year, term) 的重复插入")
                .isInstanceOf(DataIntegrityViolationException.class);

        CourseEnrollment otherTerm = newEnrollment(student, course, YEAR_2024, 2, "enrolled");
        assertThat(courseEnrollmentMapper.insertEnrollment(otherTerm)).isEqualTo(1);
        assertThat(otherTerm.getId()).isNotNull();
        assertThat(queryLong(
                "SELECT COUNT(*) FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 2",
                student, course, YEAR_2024)).isEqualTo(1);
    }

    @Test
    void upsertGradeIsIdempotentAndAdvancesGradedAt() throws InterruptedException {
        long student = seedStudentId("student01");
        long course = courseId(SPRING_TITLE);
        long teacher = instructorId("teacher01");

        assertThat(courseEnrollmentMapper.upsertGrade(student, course, YEAR_2024, 1,
                new BigDecimal("88"), teacher)).isEqualTo(1);
        assertThat(scoreOf(student, course, YEAR_2024, 1)).isEqualByComparingTo("88");
        assertThat(statusOf(student, course, YEAR_2024, 1)).isEqualTo("completed");
        assertThat(queryNullableLong(
                "SELECT graded_by FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 1",
                student, course, YEAR_2024)).isEqualTo(teacher);
        OffsetDateTime firstGradedAt = gradedAtOf(student, course, YEAR_2024, 1);
        assertThat(firstGradedAt).isNotNull();

        Thread.sleep(50);
        assertThat(courseEnrollmentMapper.upsertGrade(student, course, YEAR_2024, 1,
                new BigDecimal("91"), teacher)).isEqualTo(1);

        assertThat(queryLong(
                "SELECT COUNT(*) FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 1",
                student, course, YEAR_2024)).isEqualTo(1);
        assertThat(scoreOf(student, course, YEAR_2024, 1)).isEqualByComparingTo("91");
        assertThat(gradedAtOf(student, course, YEAR_2024, 1)).isAfter(firstGradedAt);
    }

    @Test
    void courseRankingUsesRankWithTiesAndSkipsNumbers() {
        long course = courseId(SPRING_TITLE);

        List<CourseGradeVO> rows = courseEnrollmentMapper.singleCourseRanking(course, YEAR_2024, false, 10, 0);

        assertThat(rows).hasSize(4);
        assertThat(rows).extracting(CourseGradeVO::ranking).containsExactly(1L, 1L, 3L, 4L);
        assertThat(rows.get(0).score()).isEqualByComparingTo("95");
        assertThat(rows.get(1).score()).isEqualByComparingTo("95");
        assertThat(rows.get(2).score()).isEqualByComparingTo("88");
        assertThat(rows.get(3).score()).isEqualByComparingTo("59");
    }

    @Test
    void courseRankingAllEqualScoresShareFirstPlace() {
        long course = courseId(SPRING_TITLE);
        int updated = executeUpdate(
                "UPDATE course_enrollment SET score = 90 "
                        + "WHERE course_id = ? AND academic_year = ? AND status = 'completed'::enrollment_status",
                course, YEAR_2024);
        assertThat(updated).isEqualTo(4);

        List<CourseGradeVO> rows = courseEnrollmentMapper.singleCourseRanking(course, YEAR_2024, false, 10, 0);

        assertThat(rows).hasSize(4);
        assertThat(rows).extracting(CourseGradeVO::ranking).containsOnly(1L);
    }

    @Test
    void ungradedAndDroppedRowsExcludedFromRanking() {
        long course = courseId(SPRING_TITLE);
        long ungraded = studentIdByStatus(course, YEAR_2024, "enrolled");
        long dropped = studentIdByStatus(course, YEAR_2024, "dropped");

        List<CourseGradeVO> scoredOnly = courseEnrollmentMapper.singleCourseRanking(course, YEAR_2024, false, 10, 0);
        assertThat(scoredOnly).hasSize(4);
        assertThat(scoredOnly).extracting(CourseGradeVO::studentId).doesNotContain(ungraded, dropped);
        assertThat(courseEnrollmentMapper.singleCourseRankingCount(course, YEAR_2024, false)).isEqualTo(4);

        List<CourseGradeVO> withUngraded = courseEnrollmentMapper.singleCourseRanking(course, YEAR_2024, true, 10, 0);
        assertThat(withUngraded).hasSize(5);
        assertThat(withUngraded).extracting(CourseGradeVO::studentId).doesNotContain(dropped);
        CourseGradeVO tail = withUngraded.get(withUngraded.size() - 1);
        assertThat(tail.studentId()).isEqualTo(ungraded);
        assertThat(tail.ranking()).isNull();
        assertThat(tail.score()).isNull();
        assertThat(courseEnrollmentMapper.singleCourseRankingCount(course, YEAR_2024, true)).isEqualTo(5);

        // dropped 是状态位而非删行：行保留、score 恒为 NULL
        assertThat(queryLong(
                "SELECT COUNT(*) FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND status = 'dropped'::enrollment_status",
                dropped, course)).isEqualTo(1);
        assertThat(queryBigDecimal(
                "SELECT score FROM course_enrollment WHERE student_id = ? AND course_id = ?",
                dropped, course)).isNull();
    }

    @Test
    void dropGuardRetainsRowAndReviveRestoresEnrollment() {
        long course = courseId(SPRING_TITLE);
        long student = studentIdByStatus(course, YEAR_2024, "enrolled");
        long enrollmentId = queryLong(
                "SELECT id FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 1",
                student, course, YEAR_2024);

        assertThat(courseEnrollmentMapper.dropGuard(enrollmentId, 233_103L)).isZero();
        assertThat(courseEnrollmentMapper.dropGuard(enrollmentId, student)).isEqualTo(1);
        assertThat(statusOf(student, course, YEAR_2024, 1)).isEqualTo("dropped");
        assertThat(queryLong("SELECT COUNT(*) FROM course_enrollment WHERE id = ?", enrollmentId)).isEqualTo(1);
        assertThat(queryBigDecimal("SELECT score FROM course_enrollment WHERE id = ?", enrollmentId)).isNull();
        assertThat(courseEnrollmentMapper.countActiveByStudentAndCourse(student, course)).isZero();

        assertThat(courseEnrollmentMapper.dropGuard(enrollmentId, student)).isZero();

        assertThat(courseEnrollmentMapper.reviveEnrollment(student, course, YEAR_2024, 1)).isEqualTo(1);
        assertThat(statusOf(student, course, YEAR_2024, 1)).isEqualTo("enrolled");
        assertThat(courseEnrollmentMapper.countActiveByStudentAndCourse(student, course)).isEqualTo(1);
        assertThat(courseEnrollmentMapper.reviveEnrollment(student, course, YEAR_2024, 1)).isZero();
    }

    @Test
    void emptyClassRankingReturnsEmptyWithoutError() {
        AdminClass emptyClass = new AdminClass();
        emptyClass.setName("IT 空班级");
        emptyClass.setGradeYear(2024);
        emptyClass.setMajor("软件工程");
        assertThat(adminClassMapper.insert(emptyClass)).isEqualTo(1);

        assertThat(courseEnrollmentMapper.classRanking(emptyClass.getId(), false, null, 10, 0)).isEmpty();
        assertThat(courseEnrollmentMapper.classRankingCount(emptyClass.getId(), false, null)).isZero();
    }

    @Test
    void unassignedRankingFindsStudentsWithoutClass() {
        long unassigned = queryLong("SELECT id FROM student WHERE class_id IS NULL");

        List<ClassRankVO> rows = courseEnrollmentMapper.classRanking(null, true, null, 10, 0);

        assertThat(rows).hasSize(1);
        ClassRankVO row = rows.get(0);
        assertThat(row.studentId()).isEqualTo(unassigned);
        assertThat(row.className()).isNull();
        assertThat(row.ranking()).isEqualTo(1L);
        assertThat(row.avgScore()).isEqualByComparingTo("90.00");
        assertThat(courseEnrollmentMapper.classRankingCount(null, true, null)).isEqualTo(1);
    }

    @Test
    void passLineAtSixtyDrivesTotalCredits() {
        long course = courseId(SPRING_TITLE);
        long student = studentIdByScore(course, YEAR_2024, "59");

        assertThat(totalCredits(student)).isEqualByComparingTo("0.0");

        assertThat(studentMapper.recomputeTotalCredits(student, PASS_SCORE)).isEqualTo(1);
        assertThat(totalCredits(student)).isEqualByComparingTo("0.0");
        assertThat(totalCredits(student)).isEqualByComparingTo(aggregateCredits(student));

        executeUpdate(
                "UPDATE course_enrollment SET score = 60 "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 1",
                student, course, YEAR_2024);
        assertThat(studentMapper.recomputeTotalCredits(student, PASS_SCORE)).isEqualTo(1);
        assertThat(totalCredits(student)).isEqualByComparingTo("4.0");
        assertThat(totalCredits(student)).isEqualByComparingTo(aggregateCredits(student));

        executeUpdate(
                "UPDATE course_enrollment SET score = 40 "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = 1",
                student, course, YEAR_2024);
        assertThat(studentMapper.recomputeTotalCredits(student, PASS_SCORE)).isEqualTo(1);
        assertThat(totalCredits(student)).isEqualByComparingTo("0.0");
        assertThat(totalCredits(student)).isEqualByComparingTo(aggregateCredits(student));
    }

    @Test
    void rankingTieBreakIsStableAcrossQueries() {
        long spring = courseId(SPRING_TITLE);
        long student1 = seedStudentId("student01");
        long student2 = seedStudentId("student02");
        long student3 = studentIdByScore(spring, YEAR_2024, "88");
        long student4 = studentIdByScore(spring, YEAR_2024, "59");
        long student7 = studentIdByScore(spring, YEAR_2023, "78");
        long student8 = queryLong("SELECT id FROM student WHERE class_id IS NULL");

        List<Long> first = courseEnrollmentMapper.classRanking(null, false, null, 10, 0)
                .stream().map(ClassRankVO::studentId).toList();
        List<Long> second = courseEnrollmentMapper.classRanking(null, false, null, 10, 0)
                .stream().map(ClassRankVO::studentId).toList();

        // 90 分并列时按 student_id 升序稳定：student1(id 小) 在 student8 之前
        assertThat(first).containsExactly(student1, student8, student3, student7, student2, student4);
        assertThat(second).containsExactlyElementsOf(first);
    }

    @Test
    void nullScoreAggregatesStayNullInVo() {
        long course = courseId(SPRING_TITLE);
        long student = studentIdByStatus(course, YEAR_2024, "enrolled");

        assertThat(courseEnrollmentMapper.selectWeightedAverage(student, null)).isNull();
        assertThat(courseEnrollmentMapper.selectSimpleAverage(student, null)).isNull();

        StudentProfileVO profile = studentMapper.selectStudentProfile(student);
        assertThat(profile).isNotNull();
        assertThat(profile.avgScore()).isNull();
        assertThat(profile.completedCount()).isZero();
        assertThat(profile.enrolledCount()).isEqualTo(1L);
        assertThat(profile.totalCredits()).isEqualByComparingTo("0.0");
    }

    @Test
    void weightedAverageUsesCreditsAndNullif() {
        long spring = courseId(SPRING_TITLE);
        long vue = courseId(VUE_TITLE);
        long student = seedStudentId("student01");

        // (95*4 + 85*3) / 7 = 90.714... → DECIMAL(5,2) 四舍五入 90.71
        assertThat(courseEnrollmentMapper.selectWeightedAverage(student, null)).isEqualByComparingTo("90.71");
        assertThat(courseEnrollmentMapper.selectSimpleAverage(student, null)).isEqualByComparingTo("90.00");

        assertThat(executeUpdate("UPDATE course SET credit = 0 WHERE id IN (?, ?)", spring, vue)).isEqualTo(2);

        // 全部 credit = 0 → NULLIF(SUM(credit), 0) 返回 NULL，绝不除零报错
        assertThat(courseEnrollmentMapper.selectWeightedAverage(student, null)).isNull();
        assertThat(courseEnrollmentMapper.selectSimpleAverage(student, null)).isEqualByComparingTo("90.00");
    }

    @Test
    void checkConstraintRejectsOutOfRangeScore() {
        long course = courseId(SPRING_TITLE);
        long student = seedStudentId("student01");
        long teacher = instructorId("teacher01");

        assertThatThrownBy(() -> courseEnrollmentMapper.upsertGrade(student, course, YEAR_2024, 1,
                new BigDecimal("120"), teacher))
                .as("ck_enrollment_score 应拒绝 120")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> courseEnrollmentMapper.upsertGrade(student, course, YEAR_2024, 1,
                new BigDecimal("-1"), teacher))
                .as("ck_enrollment_score 应拒绝 -1")
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void completedStatusRequiresScore() {
        CourseEnrollment invalid = newEnrollment(seedStudentId("student01"), courseId(VUE_TITLE),
                "2025-2026", 1, "completed");

        assertThatThrownBy(() -> courseEnrollmentMapper.insertEnrollment(invalid))
                .as("ck_enrollment_completed_score 应拒绝 completed 且 score 为 NULL")
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void checkConstraintRejectsMalformedAcademicYear() {
        long student = seedStudentId("student01");
        long course = courseId(VUE_TITLE);

        for (String badYear : List.of("2024-25", "abcd-1234")) {
            CourseEnrollment invalid = newEnrollment(student, course, badYear, 1, "enrolled");
            assertThatThrownBy(() -> courseEnrollmentMapper.insertEnrollment(invalid))
                    .as("ck_enrollment_academic_year 应拒绝 %s", badYear)
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void courseDeleteRestrictedByEnrollmentRows() {
        long course = courseId(SPRING_TITLE);
        assertThat(queryLong("SELECT COUNT(*) FROM course_enrollment WHERE course_id = ?", course)).isPositive();

        assertThatThrownBy(() -> courseMapper.deleteById(course))
                .as("course_enrollment.course_id 的 ON DELETE RESTRICT 应阻止删除有选课的课程")
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(queryLong("SELECT COUNT(*) FROM course WHERE id = ?", course)).isEqualTo(1);
    }

    @Test
    void distinctAcademicYearsDeduplicatesAndSortsDesc() {
        assertThat(courseEnrollmentMapper.selectDistinctAcademicYears())
                .containsExactly(YEAR_2024, YEAR_2023);
    }

    @Test
    void classRankingPaginationAndCountMatchRows() {
        long class1 = classId("计算机 2401");
        long student1 = seedStudentId("student01");
        long student2 = seedStudentId("student02");
        long spring = courseId(SPRING_TITLE);
        long student3 = studentIdByScore(spring, YEAR_2024, "88");
        long student4 = studentIdByScore(spring, YEAR_2024, "59");

        assertThat(courseEnrollmentMapper.classRankingCount(class1, false, null)).isEqualTo(4);
        List<ClassRankVO> all = courseEnrollmentMapper.classRanking(class1, false, null, 10, 0);
        assertThat(all).hasSize(4);
        assertThat(all).extracting(ClassRankVO::studentId)
                .containsExactly(student1, student3, student2, student4);

        List<ClassRankVO> firstPage = courseEnrollmentMapper.classRanking(class1, false, null, 2, 0);
        List<ClassRankVO> secondPage = courseEnrollmentMapper.classRanking(class1, false, null, 2, 2);
        assertThat(firstPage).extracting(ClassRankVO::studentId).containsExactly(student1, student3);
        assertThat(secondPage).extracting(ClassRankVO::studentId).containsExactly(student2, student4);
        assertThat(courseEnrollmentMapper.classRanking(class1, false, null, 2, 10)).isEmpty();

        assertThat(courseEnrollmentMapper.classRankingCount(null, false, null)).isEqualTo(6);
        assertThat(courseEnrollmentMapper.classRanking(null, false, null, 10, 0)).hasSize(6);
    }

    @Test
    void teacherCourseAveragesComputeRealAggregates() {
        long teacher = instructorId("teacher01");
        long spring = courseId(SPRING_TITLE);

        List<CourseAverageVO> yearRows = courseEnrollmentMapper.teacherCourseAverages(teacher, YEAR_2024, PASS_SCORE);
        assertThat(yearRows).hasSize(1);
        CourseAverageVO year = yearRows.get(0);
        assertThat(year.courseId()).isEqualTo(spring);
        assertThat(year.enrolledCount()).isEqualTo(5L);
        assertThat(year.gradedCount()).isEqualTo(4L);
        assertThat(year.avgScore()).isEqualByComparingTo("84.25");
        assertThat(year.maxScore()).isEqualByComparingTo("95.00");
        assertThat(year.minScore()).isEqualByComparingTo("59.00");
        assertThat(year.passRate()).isEqualByComparingTo("75.00");

        List<CourseAverageVO> allRows = courseEnrollmentMapper.teacherCourseAverages(teacher, null, PASS_SCORE);
        assertThat(allRows).hasSize(1);
        CourseAverageVO all = allRows.get(0);
        assertThat(all.enrolledCount()).isEqualTo(6L);
        assertThat(all.gradedCount()).isEqualTo(5L);
        assertThat(all.avgScore()).isEqualByComparingTo("83.00");
        assertThat(all.passRate()).isEqualByComparingTo("80.00");

        List<TeachingCourseVO> teaching = courseEnrollmentMapper.selectTeachingCourses(teacher, null, 10, 0);
        assertThat(teaching).hasSize(1);
        TeachingCourseVO teachingCourse = teaching.get(0);
        assertThat(teachingCourse.id()).isEqualTo(spring);
        assertThat(teachingCourse.status()).isEqualTo("published");
        assertThat(teachingCourse.academicYear()).isEqualTo(YEAR_2024);
        assertThat(teachingCourse.enrolledCount()).isEqualTo(6L);
        assertThat(teachingCourse.gradedCount()).isEqualTo(5L);
        assertThat(teachingCourse.avgScore()).isEqualByComparingTo("83.00");
        assertThat(courseEnrollmentMapper.countTeachingCourses(teacher, null)).isEqualTo(1);
        assertThat(courseEnrollmentMapper.selectTeachingCourses(teacher, "draft", 10, 0)).isEmpty();
        assertThat(courseEnrollmentMapper.countTeachingCourses(teacher, "draft")).isZero();
    }

    @Test
    void recomputeTotalCreditsMatchesDirectAggregate() {
        List<Long> studentIds = queryLongs("SELECT id FROM student ORDER BY id ASC");
        assertThat(studentIds).isNotEmpty();

        for (Long studentId : studentIds) {
            assertThat(studentMapper.recomputeTotalCredits(studentId, PASS_SCORE)).isEqualTo(1);
            assertThat(queryBigDecimal("SELECT total_credits FROM student WHERE id = ?", studentId))
                    .as("学生 %s 的 total_credits 应等于同口径聚合", studentId)
                    .isEqualByComparingTo(aggregateCredits(studentId));
        }

        long student1 = seedStudentId("student01");
        long failing = studentIdByScore(courseId(SPRING_TITLE), YEAR_2024, "59");
        assertThat(totalCredits(student1)).isEqualByComparingTo("7.0");
        assertThat(totalCredits(failing)).isEqualByComparingTo("0.0");
    }

    @Test
    void deleteGuardsCountEnrollmentRows() {
        long spring = courseId(SPRING_TITLE);
        long vue = courseId(VUE_TITLE);
        long student1 = seedStudentId("student01");
        long dropped = studentIdByStatus(spring, YEAR_2024, "dropped");
        long teacher1 = instructorId("teacher01");
        long teacher2 = instructorId("teacher02");

        assertThat(courseEnrollmentMapper.countByCourseId(spring)).isEqualTo(7);
        assertThat(courseEnrollmentMapper.countByCourseId(vue)).isEqualTo(4);
        assertThat(courseEnrollmentMapper.countActiveEnrollments(student1)).isEqualTo(2);
        assertThat(courseEnrollmentMapper.countActiveEnrollments(dropped)).isEqualTo(1);
        assertThat(courseEnrollmentMapper.countGradedByInstructor(teacher1)).isEqualTo(5);
        assertThat(courseEnrollmentMapper.countGradedByInstructor(teacher2)).isEqualTo(4);
    }

    private long courseId(String title) {
        return queryLong("SELECT id FROM course WHERE title = ?", title);
    }

    private long classId(String name) {
        return queryLong("SELECT id FROM admin_class WHERE name = ?", name);
    }

    private long seedStudentId(String username) {
        return queryLong(
                "SELECT s.id FROM student s JOIN users u ON u.id = s.user_id WHERE u.username = ?",
                username);
    }

    private long instructorId(String username) {
        return queryLong(
                "SELECT i.id FROM instructor i JOIN users u ON u.id = i.user_id WHERE u.username = ?",
                username);
    }

    private long studentIdByScore(long courseId, String academicYear, String score) {
        return queryLong(
                "SELECT student_id FROM course_enrollment "
                        + "WHERE course_id = ? AND academic_year = ? AND score = ? "
                        + "AND status = 'completed'::enrollment_status",
                courseId, academicYear, new BigDecimal(score));
    }

    private long studentIdByStatus(long courseId, String academicYear, String status) {
        return queryLong(
                "SELECT student_id FROM course_enrollment "
                        + "WHERE course_id = ? AND academic_year = ? AND status = ?::enrollment_status",
                courseId, academicYear, status);
    }

    private CourseEnrollment newEnrollment(long studentId, long courseId, String academicYear,
                                           int term, String status) {
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudentId(studentId);
        enrollment.setCourseId(courseId);
        enrollment.setAcademicYear(academicYear);
        enrollment.setTerm(term);
        enrollment.setStatus(status);
        return enrollment;
    }

    private BigDecimal scoreOf(long studentId, long courseId, String academicYear, int term) {
        return queryBigDecimal(
                "SELECT score FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = ?",
                studentId, courseId, academicYear, term);
    }

    private String statusOf(long studentId, long courseId, String academicYear, int term) {
        return queryString(
                "SELECT status::text FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = ?",
                studentId, courseId, academicYear, term);
    }

    private OffsetDateTime gradedAtOf(long studentId, long courseId, String academicYear, int term) {
        return queryTimestamp(
                "SELECT graded_at FROM course_enrollment "
                        + "WHERE student_id = ? AND course_id = ? AND academic_year = ? AND term = ?",
                studentId, courseId, academicYear, term);
    }

    private BigDecimal totalCredits(long studentId) {
        return queryBigDecimal("SELECT total_credits FROM student WHERE id = ?", studentId);
    }

    /** 与 {@code StudentMapper.recomputeTotalCredits} 同口径的直接聚合，用于证明 stored == aggregate。 */
    private BigDecimal aggregateCredits(long studentId) {
        return queryBigDecimal(
                "SELECT COALESCE(SUM(c.credit), 0) "
                        + "FROM course_enrollment e JOIN course c ON c.id = e.course_id "
                        + "WHERE e.student_id = ? AND e.status = 'completed'::enrollment_status "
                        + "AND e.score >= 60",
                studentId);
    }
}
