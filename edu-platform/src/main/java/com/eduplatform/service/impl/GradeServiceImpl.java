package com.eduplatform.service.impl;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.ClassRankQuery;
import com.eduplatform.dto.CourseGradeQuery;
import com.eduplatform.dto.GradeEntryDTO;
import com.eduplatform.dto.TeacherCourseDTO;
import com.eduplatform.dto.TeachingCourseQuery;
import com.eduplatform.dto.YearlyAvgQuery;
import com.eduplatform.entity.Course;
import com.eduplatform.entity.Student;
import com.eduplatform.mapper.CategoryMapper;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.GradeService;
import com.eduplatform.vo.ClassRankVO;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.CourseGradeVO;
import com.eduplatform.vo.CreditsVO;
import com.eduplatform.vo.GradeEntryResultVO;
import com.eduplatform.vo.GradeEntryRowVO;
import com.eduplatform.vo.TeacherProfileVO;
import com.eduplatform.vo.TeachingCourseVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 教师领域服务实现：个人中心、开课/取消开课、排名统计、花名册与批量录分。
 *
 * <p>所有 teacher 端点以显式 {@code instructorId} 传递身份（演示态无鉴权）。服务端仍做归属校验：
 * 非本人课程一律 {@link ForbiddenException}（403），保证功能自洽。排名/聚合 SQL 全部下推，
 * Java 侧不排序、不求和。
 */
@Service
public class GradeServiceImpl implements GradeService {

    /** 及格线：与 {@code StudentMapper.recomputeTotalCredits} 唯一口径一致（>= 60 才计学分）。 */
    private static final BigDecimal PASS_SCORE = BigDecimal.valueOf(60);

    private static final BigDecimal MAX_CREDIT = BigDecimal.valueOf(20);
    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;
    private static final BigDecimal MAX_SCORE = BigDecimal.valueOf(100);

    /** 开课学年格式：YYYY-YYYY（与数据库 ck_course_academic_year 一致）。 */
    private static final Pattern ACADEMIC_YEAR = Pattern.compile("^\\d{4}-\\d{4}$");

    /** details 预校验用；FAIL_ON_TRAILING_TOKENS 让 {@code {"a":1} 垃圾} 这类尾巴也判定为非法。 */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private final CourseEnrollmentMapper enrollmentMapper;
    private final CourseMapper courseMapper;
    private final InstructorMapper instructorMapper;
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final CategoryMapper categoryMapper;

    public GradeServiceImpl(CourseEnrollmentMapper enrollmentMapper, CourseMapper courseMapper,
                            InstructorMapper instructorMapper, UserMapper userMapper,
                            StudentMapper studentMapper, CategoryMapper categoryMapper) {
        this.enrollmentMapper = enrollmentMapper;
        this.courseMapper = courseMapper;
        this.instructorMapper = instructorMapper;
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherProfileVO teacherProfile(Long instructorId) {
        TeacherProfileVO profile = instructorId == null ? null : userMapper.selectTeacherProfile(instructorId);
        if (profile == null) {
            throw new NotFoundException("讲师不存在");
        }
        return profile;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<TeachingCourseVO> teachingCourses(TeachingCourseQuery query) {
        long total = enrollmentMapper.countTeachingCourses(query.instructorId(), query.status());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        int offset = (query.pageNum() - 1) * query.pageSize();
        List<TeachingCourseVO> records = enrollmentMapper.selectTeachingCourses(
                query.instructorId(), query.status(), query.pageSize(), offset);
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTeachingCourse(TeacherCourseDTO dto) {
        if (dto == null) {
            throw new ValidationException("课程信息不能为空");
        }
        if (dto.instructorId() == null) {
            throw new ValidationException("必须指定讲师");
        }
        if (instructorMapper.selectById(dto.instructorId()) == null) {
            throw new NotFoundException("讲师不存在");
        }
        String title = dto.title() == null ? null : dto.title().trim();
        if (title == null || title.isEmpty()) {
            throw new ValidationException("课程标题不能为空");
        }
        if (title.length() > 200) {
            throw new ValidationException("课程标题不能超过 200 个字符");
        }
        if (dto.categoryId() != null && categoryMapper.selectById(dto.categoryId()) == null) {
            throw new NotFoundException("分类不存在");
        }
        BigDecimal price = dto.price() == null ? BigDecimal.ZERO : dto.price();
        if (price.signum() < 0) {
            throw new ValidationException("课程价格不能为负数");
        }
        if (price.scale() > 2) {
            throw new ValidationException("课程价格最多两位小数");
        }
        if (dto.credit() == null) {
            throw new ValidationException("必须指定学分");
        }
        BigDecimal credit = dto.credit();
        if (credit.signum() < 0 || credit.compareTo(MAX_CREDIT) > 0) {
            throw new ValidationException("学分必须在 0 到 20 之间");
        }
        if (credit.scale() > 1) {
            throw new ValidationException("学分最多一位小数");
        }
        String academicYear = dto.academicYear() == null ? null : dto.academicYear().trim();
        if (academicYear == null || academicYear.isEmpty()) {
            throw new ValidationException("必须指定学年");
        }
        if (!ACADEMIC_YEAR.matcher(academicYear).matches()) {
            throw new ValidationException("学年格式应为 2024-2025");
        }
        Integer term = dto.term();
        if (term == null || (term != 1 && term != 2)) {
            throw new ValidationException("学期只能是 1 或 2");
        }
        String schedule = dto.schedule() == null ? null : dto.schedule().trim();
        if (schedule != null && schedule.isEmpty()) {
            schedule = null;
        }
        if (schedule != null && schedule.length() > 100) {
            throw new ValidationException("课表信息不能超过 100 个字符");
        }

        Course course = new Course();
        course.setTitle(title);
        course.setDescription(dto.description());
        course.setPrice(price);
        course.setCredit(credit);
        course.setAcademicYear(academicYear);
        course.setTerm(term);
        course.setSchedule(schedule);
        course.setInstructorId(dto.instructorId());
        course.setCategoryId(dto.categoryId());
        course.setCoverImage(dto.coverImage());
        course.setTags(normalizeTags(dto.tags()));
        course.setDetails(normalizeDetails(dto.details()));
        // 教师开课一律落为 draft，由管理员上架后才对学生可见
        course.setStatus("draft");
        courseMapper.insertCourse(course);
        return course.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelTeachingCourse(Long courseId, Long instructorId) {
        if (courseId == null) {
            throw new NotFoundException("课程不存在");
        }
        if (instructorId == null) {
            throw new ForbiddenException("这不是你开设的课程");
        }
        // 状态守卫下推到 SQL：并发取消只有一次能真正改动数据
        if (courseMapper.archiveByIdAndInstructor(courseId, instructorId) > 0) {
            return;
        }
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new NotFoundException("课程不存在");
        }
        if (!instructorId.equals(course.getInstructorId())) {
            throw new ForbiddenException("这不是你开设的课程");
        }
        throw new BusinessException("课程未处于已开设状态，无法取消");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ClassRankVO> classRanking(ClassRankQuery query) {
        long total = enrollmentMapper.classRankingCount(
                query.classId(), query.unassigned(), query.academicYear());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        int offset = (query.pageNum() - 1) * query.pageSize();
        List<ClassRankVO> records = enrollmentMapper.classRanking(
                query.classId(), query.unassigned(), query.academicYear(), query.pageSize(), offset);
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<CourseGradeVO> courseGrades(Long courseId, CourseGradeQuery query) {
        requireOwnedCourse(courseId, query.instructorId());
        long total = enrollmentMapper.singleCourseRankingCount(
                courseId, query.academicYear(), query.includeUngraded());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        int offset = (query.pageNum() - 1) * query.pageSize();
        List<CourseGradeVO> records = enrollmentMapper.singleCourseRanking(
                courseId, query.academicYear(), query.includeUngraded(), query.pageSize(), offset);
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseAverageVO> yearlyAverages(YearlyAvgQuery query) {
        return enrollmentMapper.teacherCourseAverages(
                query.instructorId(), query.academicYear(), PASS_SCORE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GradeEntryRowVO> roster(Long courseId, Long instructorId, String academicYear) {
        requireOwnedCourse(courseId, instructorId);
        String year = (academicYear == null || academicYear.isBlank()) ? null : academicYear.trim();
        return enrollmentMapper.roster(courseId, year);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GradeEntryResultVO enterGrades(Long courseId, Long instructorId, GradeEntryDTO dto) {
        requireOwnedCourse(courseId, instructorId);
        if (dto == null || dto.items() == null || dto.items().isEmpty()) {
            throw new ValidationException("至少需要一条成绩");
        }
        String academicYear = dto.academicYear() == null ? null : dto.academicYear().trim();
        if (academicYear == null || academicYear.isEmpty()) {
            throw new ValidationException("必须指定学年");
        }
        if (!ACADEMIC_YEAR.matcher(academicYear).matches()) {
            throw new ValidationException("学年格式应为 2024-2025");
        }
        Integer term = dto.term();
        if (term == null || (term != 1 && term != 2)) {
            throw new ValidationException("学期只能是 1 或 2");
        }

        // 先整批校验，再统一写库：任一行非法即整批拒绝，避免部分写入
        int skipped = 0;
        Set<Long> seen = new LinkedHashSet<>();
        List<GradeEntryDTO.Item> valid = new ArrayList<>();
        for (GradeEntryDTO.Item item : dto.items()) {
            if (item == null || item.studentId() == null) {
                skipped++;
                continue;
            }
            BigDecimal score = item.score();
            if (score == null) {
                throw new ValidationException("成绩不能为空");
            }
            if (score.compareTo(MIN_SCORE) < 0 || score.compareTo(MAX_SCORE) > 0) {
                throw new ValidationException("成绩必须在 0 到 100 之间");
            }
            if (!seen.add(item.studentId())) {
                skipped++;
                continue;
            }
            valid.add(item);
        }
        if (valid.isEmpty()) {
            throw new ValidationException("至少需要一条成绩");
        }

        // 录分前先记录每位受影响学生的当前总学分，用于响应中的学分变化直证
        Map<Long, BigDecimal> beforeCredits = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (Long studentId : seen) {
            Student student = studentMapper.selectById(studentId);
            BigDecimal credits = student == null || student.getTotalCredits() == null
                    ? BigDecimal.ZERO : student.getTotalCredits();
            beforeCredits.put(studentId, credits);
            names.put(studentId, student == null ? null : student.getName());
        }

        // 幂等覆盖写入：同一学生同一课程同一学年学期只保留一条记录
        for (GradeEntryDTO.Item item : valid) {
            enrollmentMapper.upsertGrade(item.studentId(), courseId, academicYear, term,
                    item.score(), instructorId);
        }

        // 去重后逐个全量重算总学分，并回读重算后的值
        List<CreditsVO> creditsAfter = new ArrayList<>();
        for (Long studentId : seen) {
            studentMapper.recomputeTotalCredits(studentId, PASS_SCORE);
            Student after = studentMapper.selectById(studentId);
            BigDecimal afterCredits = after == null || after.getTotalCredits() == null
                    ? BigDecimal.ZERO : after.getTotalCredits();
            String name = after != null ? after.getName() : names.get(studentId);
            creditsAfter.add(new CreditsVO(studentId, name, beforeCredits.get(studentId), afterCredits));
        }

        return new GradeEntryResultVO(valid.size(), skipped, seen.size(), creditsAfter);
    }

    /** 标签去空白、去重、去空项；空列表归一为 null，与 INSERT 的 NULL 分支一致。 */
    private static String[] normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return null;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                distinct.add(tag.trim());
            }
        }
        return distinct.isEmpty() ? null : distinct.toArray(new String[0]);
    }

    /**
     * 先把 details 校验成合法 JSON，再交给 {@code CAST(#{details} AS jsonb)}；否则 PostgreSQL
     * 抛 {@code invalid input syntax for type json}，最终变成对用户无意义的 500。
     */
    private static String normalizeDetails(String details) {
        if (details == null || details.isBlank()) {
            return null;
        }
        JsonNode parsed;
        try {
            parsed = JSON.readTree(details);
        } catch (JacksonException e) {
            throw new ValidationException("课程详情必须是合法的 JSON");
        }
        if (!parsed.isObject() && !parsed.isArray()) {
            throw new ValidationException("课程详情必须是合法的 JSON 对象或数组");
        }
        return details;
    }

    /** 校验课程存在且归属当前讲师；课程不存在 404，非本人 403。 */
    private Course requireOwnedCourse(Long courseId, Long instructorId) {
        Course course = courseId == null ? null : courseMapper.selectById(courseId);
        if (course == null) {
            throw new NotFoundException("课程不存在");
        }
        if (instructorId == null || !instructorId.equals(course.getInstructorId())) {
            throw new ForbiddenException("这不是你开设的课程");
        }
        return course;
    }
}
