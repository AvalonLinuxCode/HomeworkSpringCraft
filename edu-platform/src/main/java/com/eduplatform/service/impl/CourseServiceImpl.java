package com.eduplatform.service.impl;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.CourseDTO;
import com.eduplatform.dto.CourseQuery;
import com.eduplatform.entity.Course;
import com.eduplatform.mapper.CategoryMapper;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.service.CourseService;
import com.eduplatform.vo.CourseDetailVO;
import com.eduplatform.vo.CourseVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class CourseServiceImpl implements CourseService {

    /** details 预校验用；FAIL_ON_TRAILING_TOKENS 让 {@code {"a":1} 垃圾} 这类尾巴也判定为非法。 */
    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    /** 开课学年格式：YYYY-YYYY（与数据库 ck_course_academic_year 一致）。 */
    private static final Pattern ACADEMIC_YEAR = Pattern.compile("^\\d{4}-\\d{4}$");

    private final CourseMapper courseMapper;
    private final InstructorMapper instructorMapper;
    private final CategoryMapper categoryMapper;
    private final CourseEnrollmentMapper courseEnrollmentMapper;

    public CourseServiceImpl(CourseMapper courseMapper, InstructorMapper instructorMapper,
                             CategoryMapper categoryMapper,
                             CourseEnrollmentMapper courseEnrollmentMapper) {
        this.courseMapper = courseMapper;
        this.instructorMapper = instructorMapper;
        this.categoryMapper = categoryMapper;
        this.courseEnrollmentMapper = courseEnrollmentMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<CourseVO> list(CourseQuery query) {
        long total = courseMapper.count(query.keyword(), query.instructorId(), query.categoryId(),
                query.status(), query.academicYear());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        int offset = (query.pageNum() - 1) * query.pageSize();
        List<CourseVO> records = courseMapper.list(query.keyword(), query.instructorId(),
                query.categoryId(), query.status(), query.academicYear(), query.pageSize(), offset);
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDetailVO getById(Long id) {
        CourseDetailVO detail = id == null ? null : courseMapper.selectDetailById(id);
        if (detail == null) {
            throw new NotFoundException("课程不存在");
        }
        return detail;
    }

    @Override
    @Transactional
    public Long create(CourseDTO dto) {
        Course course = new Course();
        apply(course, dto);
        courseMapper.insertCourse(course);
        return course.getId();
    }

    @Override
    @Transactional
    public void update(Long id, CourseDTO dto) {
        Course course = requireCourse(id);
        apply(course, dto);
        courseMapper.updateCourse(course);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireCourse(id);
        // 选课/成绩记录会经外键 ON DELETE RESTRICT 阻止删除；先查后删给出可读文案，
        // 避免落到「课程存在订单记录」的误导提示（订单与选课是两回事）。
        long enrollments = courseEnrollmentMapper.countByCourseId(id);
        if (enrollments > 0) {
            throw new BusinessException("该课程存在 " + enrollments + " 条选课或成绩记录，无法删除");
        }
        try {
            courseMapper.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("课程存在订单记录，无法删除");
        }
    }

    @Override
    @Transactional
    public void publish(Long id) {
        requireCourse(id);
        // 状态守卫下推到 SQL：并发重复上架只有一次能真正改动数据
        if (courseMapper.publishById(id) == 0) {
            throw new BusinessException("课程已上架，无需重复上架");
        }
    }

    @Override
    @Transactional
    public void unpublish(Long id) {
        requireCourse(id);
        if (courseMapper.unpublishById(id) == 0) {
            throw new BusinessException("课程未上架，无法下架");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<CourseVO> search(String keyword, int pageNum, int pageSize) {
        return list(new CourseQuery(keyword, pageNum, pageSize, null, null, "published", null));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseVO> listByInstructor(Long instructorId, String status) {
        if (instructorId == null) {
            throw new ValidationException("讲师 ID 不能为空");
        }
        return courseMapper.listByInstructor(instructorId, status);
    }

    private Course requireCourse(Long id) {
        Course course = id == null ? null : courseMapper.selectById(id);
        if (course == null) {
            throw new NotFoundException("课程不存在");
        }
        return course;
    }

    /**
     * 校验并填充课程字段。create 与 update 共用同一套规则。
     */
    private void apply(Course course, CourseDTO dto) {
        if (dto == null) {
            throw new ValidationException("课程信息不能为空");
        }
        String title = dto.title() == null ? null : dto.title().trim();
        if (title == null || title.isEmpty()) {
            throw new ValidationException("课程标题不能为空");
        }
        if (title.length() > 200) {
            throw new ValidationException("课程标题不能超过 200 个字符");
        }
        if (dto.instructorId() == null) {
            throw new ValidationException("课程必须指定讲师");
        }
        if (instructorMapper.selectById(dto.instructorId()) == null) {
            throw new NotFoundException("讲师不存在");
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
        BigDecimal credit = dto.credit() == null ? BigDecimal.ZERO : dto.credit();
        if (credit.signum() < 0 || credit.compareTo(BigDecimal.valueOf(20)) > 0) {
            throw new ValidationException("学分必须在 0 到 20 之间");
        }
        if (credit.scale() > 1) {
            throw new ValidationException("学分最多一位小数");
        }
        String academicYear = dto.academicYear() == null ? null : dto.academicYear().trim();
        if (academicYear != null && academicYear.isEmpty()) {
            academicYear = null;
        }
        if (academicYear != null && !ACADEMIC_YEAR.matcher(academicYear).matches()) {
            throw new ValidationException("学年格式应为 2024-2025");
        }
        if (dto.term() != null && dto.term() != 1 && dto.term() != 2) {
            throw new ValidationException("学期只能是 1 或 2");
        }
        String schedule = dto.schedule() == null ? null : dto.schedule().trim();
        if (schedule != null && schedule.isEmpty()) {
            schedule = null;
        }
        if (schedule != null && schedule.length() > 100) {
            throw new ValidationException("课表信息不能超过 100 个字符");
        }
        course.setTitle(title);
        course.setDescription(dto.description());
        course.setPrice(price);
        course.setCredit(credit);
        course.setAcademicYear(academicYear);
        course.setTerm(dto.term());
        course.setSchedule(schedule);
        course.setInstructorId(dto.instructorId());
        course.setCategoryId(dto.categoryId());
        course.setCoverImage(dto.coverImage());
        course.setTags(normalizeTags(dto.tags()));
        course.setDetails(normalizeDetails(dto.details()));
    }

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
     * 先把 details 校验成合法 JSON，再交给 {@code CAST(#{details} AS jsonb)}。
     * 不预检的话 PostgreSQL 抛 {@code invalid input syntax for type json}，翻译后是
     * {@code DataIntegrityViolationException}，最终变成对用户毫无意义的 500。
     * 顶层只接受对象/数组，与 details 字段的实际用法（章节、评价等动态字段）一致。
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
}
