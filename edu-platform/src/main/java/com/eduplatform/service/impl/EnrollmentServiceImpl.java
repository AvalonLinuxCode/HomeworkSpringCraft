package com.eduplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.eduplatform.common.BusinessException;
import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.CatalogQuery;
import com.eduplatform.dto.EnrollmentDTO;
import com.eduplatform.dto.EnrollmentQuery;
import com.eduplatform.entity.Course;
import com.eduplatform.entity.CourseEnrollment;
import com.eduplatform.entity.Student;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.service.EnrollmentService;
import com.eduplatform.vo.CatalogCourseVO;
import com.eduplatform.vo.EnrollmentVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生选课服务：目录浏览、选课（历史退选复活）、退选（状态位不删行）与本人课程查询。
 *
 * <p>学分口径：只有 completed 且 score &gt;= {@link #PASS_SCORE_THRESHOLD} 的课程计入已修总学分，
 * 统一委托 {@code StudentMapper.recomputeTotalCredits} 全量重算，绝不做增量累加。
 */
@Service
public class EnrollmentServiceImpl implements EnrollmentService {

    /** 及格线：completed 且 score &gt;= 60 的课程才计入已修总学分（与 recomputeTotalCredits 同口径）。 */
    public static final BigDecimal PASS_SCORE_THRESHOLD = new BigDecimal("60");

    private final CourseEnrollmentMapper enrollmentMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;

    public EnrollmentServiceImpl(CourseEnrollmentMapper enrollmentMapper,
                                 StudentMapper studentMapper,
                                 CourseMapper courseMapper) {
        this.enrollmentMapper = enrollmentMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<EnrollmentVO> list(EnrollmentQuery query) {
        long total = enrollmentMapper.countEnrollments(
                query.studentId(), query.academicYear(), query.status());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        List<EnrollmentVO> records = enrollmentMapper.selectEnrollments(
                query.studentId(), query.academicYear(), query.status(),
                query.pageSize(), (query.pageNum() - 1) * query.pageSize());
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<CatalogCourseVO> catalog(CatalogQuery query) {
        long total = enrollmentMapper.countCourseCatalog(
                query.studentId(), query.keyword(), query.categoryId());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        List<CatalogCourseVO> records = enrollmentMapper.selectCourseCatalog(
                query.studentId(), query.keyword(), query.categoryId(),
                query.pageSize(), (query.pageNum() - 1) * query.pageSize());
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long enroll(EnrollmentDTO dto) {
        if (dto.studentId() == null) {
            throw new ValidationException("学生 ID 不能为空");
        }
        if (dto.courseId() == null) {
            throw new ValidationException("课程 ID 不能为空");
        }
        // 守卫顺序（契约 §2.5 S3）：学生 404 → 课程 404 → 非 published 400 → 无学年 400 → 已选 400。
        Student student = studentMapper.selectById(dto.studentId());
        if (student == null) {
            throw new NotFoundException("学生不存在");
        }
        Course course = courseMapper.selectById(dto.courseId());
        if (course == null) {
            throw new NotFoundException("课程不存在");
        }
        if (!"published".equals(course.getStatus())) {
            throw new BusinessException("该课程未开放选课");
        }
        String academicYear = course.getAcademicYear();
        if (academicYear == null || academicYear.isBlank()) {
            throw new BusinessException("该课程未设置开课学年，无法选课");
        }
        if (enrollmentMapper.countActiveByStudentAndCourse(dto.studentId(), dto.courseId()) > 0) {
            throw new BusinessException("已选修该课程");
        }
        // course.term 可空，但 course_enrollment.term 为 NOT NULL DEFAULT 1：快照时缺省按第 1 学期。
        Integer term = course.getTerm() == null ? 1 : course.getTerm();
        try {
            // 同一业务键下的历史 dropped 行按复活处理，与插入互斥，绝不产生重复选课。
            CourseEnrollment dropped = findDropped(dto.studentId(), dto.courseId(), academicYear, term);
            if (dropped != null && enrollmentMapper.reviveEnrollment(
                    dto.studentId(), dto.courseId(), academicYear, term) > 0) {
                studentMapper.recomputeTotalCredits(dto.studentId(), PASS_SCORE_THRESHOLD);
                return dropped.getId();
            }
            CourseEnrollment entity = new CourseEnrollment();
            entity.setStudentId(dto.studentId());
            entity.setCourseId(dto.courseId());
            entity.setAcademicYear(academicYear);
            entity.setTerm(term);
            entity.setStatus("enrolled");
            enrollmentMapper.insertEnrollment(entity);
            studentMapper.recomputeTotalCredits(dto.studentId(), PASS_SCORE_THRESHOLD);
            return entity.getId();
        } catch (DataIntegrityViolationException e) {
            // 并发选课撞唯一约束：翻译成业务 400，绝不允许冒成 500。
            throw new BusinessException("已选修该课程");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void drop(Long enrollmentId, Long studentId) {
        if (enrollmentId == null) {
            throw new ValidationException("选课记录 ID 不能为空");
        }
        if (studentId == null) {
            throw new ValidationException("学生 ID 不能为空");
        }
        if (enrollmentMapper.dropGuard(enrollmentId, studentId) > 0) {
            studentMapper.recomputeTotalCredits(studentId, PASS_SCORE_THRESHOLD);
            return;
        }
        // 守卫未命中：先确认记录存在，再按 404 / 403 / 400 细分原因。
        CourseEnrollment existing = enrollmentMapper.selectById(enrollmentId);
        if (existing == null) {
            throw new NotFoundException("选课记录不存在");
        }
        if (!studentId.equals(existing.getStudentId())) {
            throw new ForbiddenException("这不是你的选课记录");
        }
        if (existing.getScore() != null) {
            throw new BusinessException("该课程已有成绩，无法退选");
        }
        if ("dropped".equals(existing.getStatus())) {
            throw new BusinessException("该课程已退选，无需重复操作");
        }
        throw new BusinessException("该课程当前状态无法退选");
    }

    /**
     * 查找同一业务键下已退选的历史记录（只取 id，避免把 PG 枚举列读进实体）。
     *
     * <p>状态条件用 SQL 字面量 cast，规避 enum 列与 varchar 参数等值比较时的类型不匹配。
     */
    private CourseEnrollment findDropped(Long studentId, Long courseId, String academicYear, Integer term) {
        return enrollmentMapper.selectOne(new QueryWrapper<CourseEnrollment>()
                .select("id")
                .eq("student_id", studentId)
                .eq("course_id", courseId)
                .eq("academic_year", academicYear)
                .eq("term", term)
                .apply("status = 'dropped'::enrollment_status"));
    }
}
