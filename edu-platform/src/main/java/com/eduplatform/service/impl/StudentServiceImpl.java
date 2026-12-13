package com.eduplatform.service.impl;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.ScoreQuery;
import com.eduplatform.dto.StudentDTO;
import com.eduplatform.dto.StudentQuery;
import com.eduplatform.entity.Student;
import com.eduplatform.entity.User;
import com.eduplatform.mapper.AdminClassMapper;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.StudentService;
import com.eduplatform.vo.StudentProfileVO;
import com.eduplatform.vo.StudentScoreSheetVO;
import com.eduplatform.vo.StudentScoreVO;
import com.eduplatform.vo.StudentVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学生领域服务实现：管理员维护学籍（CRUD）+ 学生本人个人中心与成绩册。
 *
 * <p>账号与学籍拆在 users / student 两张表：新增时同一事务先建 {@code users(role='student')}
 * 再回填 {@code student.user_id}，任一步失败整体回滚。可空列依赖实体的
 * {@code FieldStrategy.ALWAYS} 才能写 NULL（移出班级、解绑账号）。
 *
 * <p>演示态无鉴权，口令只以 BCrypt 摘要入库，日志与响应绝不回显。
 */
@Service
public class StudentServiceImpl implements StudentService {

    /** 未显式提供初始口令时的演示默认值。 */
    private static final String DEFAULT_INITIAL_PASSWORD = "123456";
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 32;
    private static final int MAX_STUDENT_NO_LENGTH = 32;
    private static final int MAX_NAME_LENGTH = 50;
    private static final int MAX_GENDER_LENGTH = 4;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_EMAIL_LENGTH = 100;
    private static final int MIN_YEAR = 1949;
    private static final int MAX_YEAR = 2999;

    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final AdminClassMapper adminClassMapper;
    private final CourseEnrollmentMapper courseEnrollmentMapper;
    private final PasswordEncoder passwordEncoder;

    public StudentServiceImpl(StudentMapper studentMapper,
                              UserMapper userMapper,
                              AdminClassMapper adminClassMapper,
                              CourseEnrollmentMapper courseEnrollmentMapper,
                              PasswordEncoder passwordEncoder) {
        this.studentMapper = studentMapper;
        this.userMapper = userMapper;
        this.adminClassMapper = adminClassMapper;
        this.courseEnrollmentMapper = courseEnrollmentMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<StudentVO> list(StudentQuery query) {
        long total = studentMapper.countStudents(query.keyword(), query.classId(), query.enrollmentYear());
        if (total == 0) {
            return new PageResult<>(0, List.of());
        }
        int offset = (query.pageNum() - 1) * query.pageSize();
        List<StudentVO> records = studentMapper.selectStudents(
                query.keyword(), query.classId(), query.enrollmentYear(),
                query.pageSize(), offset);
        return new PageResult<>(total, records);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentVO getById(Long id) {
        StudentVO vo = id == null ? null : studentMapper.selectStudentVoById(id);
        if (vo == null) {
            throw new NotFoundException("学生不存在");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(StudentDTO dto) {
        String studentNo = requireStudentNo(dto.studentNo());
        String name = requireName(dto.name());
        String gender = normalizeText(dto.gender(), MAX_GENDER_LENGTH, "性别");
        String phone = normalizeText(dto.phone(), MAX_PHONE_LENGTH, "手机号");
        requireEnrollmentYear(dto.enrollmentYear());

        if (studentMapper.countByStudentNo(studentNo, null) > 0) {
            throw new BusinessException("学号已存在");
        }
        requireClass(dto.classId());

        try {
            Long userId = createAccountIfRequested(dto);

            Student entity = new Student();
            entity.setStudentNo(studentNo);
            entity.setName(name);
            entity.setGender(gender);
            entity.setClassId(dto.classId());
            entity.setEnrollmentYear(dto.enrollmentYear());
            entity.setPhone(phone);
            entity.setUserId(userId);
            // 派生列初值：无选课记录时为 0，后续只由 recomputeTotalCredits 全量重算
            entity.setTotalCredits(BigDecimal.ZERO);
            studentMapper.insert(entity);
            return entity.getId();
        } catch (DataIntegrityViolationException e) {
            // 并发窗口：学号 / 用户名 / 邮箱撞唯一约束
            throw new BusinessException("学号、用户名或邮箱已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StudentDTO dto) {
        Student entity = requireStudent(id);
        String studentNo = requireStudentNo(dto.studentNo());
        String name = requireName(dto.name());
        String gender = normalizeText(dto.gender(), MAX_GENDER_LENGTH, "性别");
        String phone = normalizeText(dto.phone(), MAX_PHONE_LENGTH, "手机号");
        requireEnrollmentYear(dto.enrollmentYear());

        if (studentMapper.countByStudentNo(studentNo, id) > 0) {
            throw new BusinessException("学号已存在");
        }
        requireClass(dto.classId());
        syncEmail(entity, dto.email());

        entity.setStudentNo(studentNo);
        entity.setName(name);
        entity.setGender(gender);
        entity.setClassId(dto.classId());
        entity.setEnrollmentYear(dto.enrollmentYear());
        entity.setPhone(phone);
        try {
            studentMapper.updateById(entity);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("学号已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Student entity = requireStudent(id);
        long enrollments = courseEnrollmentMapper.countActiveEnrollments(id);
        if (enrollments > 0) {
            throw new BusinessException("该学生存在 " + enrollments + " 条选课或成绩记录，无法删除");
        }
        try {
            if (studentMapper.deleteById(id) == 0) {
                throw new NotFoundException("学生不存在");
            }
        } catch (DataIntegrityViolationException e) {
            // 并发窗口：count 通过但 delete 时被选课外键拦截
            throw new BusinessException("该学生存在选课或成绩记录，无法删除");
        }
        // 学籍删除后账号可能仍存活（userId 非空时显式清理，覆盖 user_id 为 NULL 的分支）
        if (entity.getUserId() != null) {
            userMapper.deleteById(entity.getUserId());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public StudentProfileVO profile(Long studentId) {
        StudentProfileVO vo = studentId == null ? null : studentMapper.selectStudentProfile(studentId);
        if (vo == null) {
            throw new NotFoundException("学生不存在");
        }
        return vo;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentScoreSheetVO scoreSheet(ScoreQuery query) {
        if (query.studentId() == null) {
            throw new ValidationException("学生 ID 不能为空");
        }
        Student student = requireStudent(query.studentId());
        List<StudentScoreVO> records = courseEnrollmentMapper
                .studentScoreSheet(query.studentId(), query.academicYear());
        BigDecimal weightedAverage = courseEnrollmentMapper
                .selectWeightedAverage(query.studentId(), query.academicYear());
        BigDecimal simpleAverage = courseEnrollmentMapper
                .selectSimpleAverage(query.studentId(), query.academicYear());
        int passCount = (int) records.stream()
                .filter(row -> row.score() != null)
                .filter(row -> row.score().compareTo(EnrollmentServiceImpl.PASS_SCORE_THRESHOLD) >= 0)
                .count();
        return new StudentScoreSheetVO(query.academicYear(), weightedAverage, simpleAverage,
                student.getTotalCredits(), records.size(), passCount, records);
    }

    /**
     * 按需创建学生账号：username 非空才建账号（users.username NOT NULL）；
     * 返回新账号 id，未建账号时返回 null。
     */
    private Long createAccountIfRequested(StudentDTO dto) {
        String username = normalizeText(dto.username(), 50, "用户名");
        if (username == null) {
            return null;
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException("用户名已存在");
        }
        String email = normalizeText(dto.email(), MAX_EMAIL_LENGTH, "邮箱");
        if (email == null) {
            // users.email 为 NOT NULL，建账号必须提供邮箱
            throw new ValidationException("创建账号时邮箱不能为空");
        }
        if (userMapper.selectByEmail(email) != null) {
            throw new BusinessException("邮箱已被使用");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setRole("student");
        user.setPassword(passwordEncoder.encode(resolveInitialPassword(dto.initialPassword())));
        userMapper.insertUser(user);
        return user.getId();
    }

    private void syncEmail(Student entity, String rawEmail) {
        if (rawEmail == null) {
            return;
        }
        if (entity.getUserId() == null) {
            // 无登录账号时邮箱无处存放，学籍表不冗余存邮箱
            return;
        }
        String email = normalizeText(rawEmail, MAX_EMAIL_LENGTH, "邮箱");
        if (email == null) {
            // users.email 为 NOT NULL，不允许清空
            return;
        }
        User owner = userMapper.selectByEmail(email);
        if (owner != null && !owner.getId().equals(entity.getUserId())) {
            throw new BusinessException("邮箱已被使用");
        }
        userMapper.updateEmail(entity.getUserId(), email);
    }

    private static String resolveInitialPassword(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_INITIAL_PASSWORD;
        }
        String password = raw.trim();
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new ValidationException("初始密码长度应为 " + MIN_PASSWORD_LENGTH + "~" + MAX_PASSWORD_LENGTH + " 位");
        }
        return password;
    }

    private Student requireStudent(Long id) {
        Student entity = id == null ? null : studentMapper.selectById(id);
        if (entity == null) {
            throw new NotFoundException("学生不存在");
        }
        return entity;
    }

    private void requireClass(Long classId) {
        if (classId != null && adminClassMapper.selectById(classId) == null) {
            throw new NotFoundException("班级不存在");
        }
    }

    private static String requireStudentNo(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("学号不能为空");
        }
        String studentNo = raw.trim();
        if (studentNo.length() > MAX_STUDENT_NO_LENGTH) {
            throw new ValidationException("学号不能超过 " + MAX_STUDENT_NO_LENGTH + " 个字符");
        }
        return studentNo;
    }

    private static String requireName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("学生姓名不能为空");
        }
        String name = raw.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("学生姓名不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }
        return name;
    }

    private static Integer requireEnrollmentYear(Integer enrollmentYear) {
        if (enrollmentYear != null && (enrollmentYear < MIN_YEAR || enrollmentYear > MAX_YEAR)) {
            throw new ValidationException("入学年份必须在 " + MIN_YEAR + " 到 " + MAX_YEAR + " 之间");
        }
        return enrollmentYear;
    }

    private static String normalizeText(String raw, int maxLength, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        if (value.length() > maxLength) {
            throw new ValidationException(fieldName + "不能超过 " + maxLength + " 个字符");
        }
        return value;
    }
}
