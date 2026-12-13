package com.eduplatform.service.impl;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.InstructorDTO;
import com.eduplatform.dto.InstructorQuery;
import com.eduplatform.entity.Instructor;
import com.eduplatform.entity.User;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.InstructorService;
import com.eduplatform.vo.InstructorVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstructorServiceImpl implements InstructorService {

    /** 前台不分页列表的硬上限：讲师过千时首页/下拉框不会被一次全表拖死。 */
    public static final int FRONT_MAX = 200;

    /** 未显式提供初始口令时的演示默认值。 */
    private static final String DEFAULT_INITIAL_PASSWORD = "123456";
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 32;

    private final InstructorMapper instructorMapper;
    private final CourseMapper courseMapper;
    private final UserMapper userMapper;
    private final CourseEnrollmentMapper courseEnrollmentMapper;
    private final PasswordEncoder passwordEncoder;

    public InstructorServiceImpl(InstructorMapper instructorMapper,
                                 CourseMapper courseMapper,
                                 UserMapper userMapper,
                                 CourseEnrollmentMapper courseEnrollmentMapper,
                                 PasswordEncoder passwordEncoder) {
        this.instructorMapper = instructorMapper;
        this.courseMapper = courseMapper;
        this.userMapper = userMapper;
        this.courseEnrollmentMapper = courseEnrollmentMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InstructorVO> listAll() {
        return instructorMapper.list(null, FRONT_MAX, 0).stream()
                .map(InstructorVO::from)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(InstructorDTO dto) {
        Instructor entity = new Instructor();
        apply(dto, entity);
        try {
            Long userId = createAccountIfRequested(dto);
            if (userId != null) {
                entity.setUserId(userId);
            }
            instructorMapper.insert(entity);
        } catch (DataIntegrityViolationException e) {
            // 并发窗口：用户名 / 邮箱撞唯一约束
            throw new BusinessException("用户名或邮箱已存在");
        }
        return entity.getId();
    }

    @Override
    public InstructorVO getById(Long id) {
        return InstructorVO.from(requireInstructor(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, InstructorDTO dto) {
        Instructor entity = requireInstructor(id);
        apply(dto, entity);
        syncEmail(entity, dto.email());
        try {
            instructorMapper.updateById(entity);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("邮箱已被使用");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Instructor entity = requireInstructor(id); // 不存在时抛 NotFoundException（与 getById/update 一致）
        long courses = courseMapper.countByInstructorId(id);
        if (courses > 0) {
            throw new BusinessException("该讲师名下存在 " + courses + " 门课程，无法删除");
        }
        long graded = courseEnrollmentMapper.countGradedByInstructor(id);
        if (graded > 0) {
            throw new BusinessException("该讲师名下存在 " + graded + " 条录分记录，无法删除");
        }
        try {
            if (instructorMapper.deleteById(id) == 0) {
                throw new NotFoundException("讲师不存在");
            }
        } catch (DataIntegrityViolationException e) {
            // 并发场景：count 通过但 delete 时被外键约束拦截
            throw new BusinessException("该讲师名下存在课程或录分记录，无法删除");
        }
        // 档案删除后显式清理账号，避免出现可登录的孤儿账号
        if (entity.getUserId() != null) {
            userMapper.deleteById(entity.getUserId());
        }
    }

    @Override
    public PageResult<InstructorVO> list(InstructorQuery query) {
        long total = instructorMapper.count(query.keyword());
        List<InstructorVO> records = instructorMapper
                .list(query.keyword(), query.pageSize(), (query.pageNum() - 1) * query.pageSize())
                .stream()
                .map(InstructorVO::from)
                .toList();
        return new PageResult<>(total, records);
    }

    private static void apply(InstructorDTO dto, Instructor entity) {
        if (dto.name() == null || dto.name().isBlank()) {
            throw new ValidationException("讲师姓名不能为空");
        }
        entity.setName(dto.name().trim());
        entity.setAvatar(dto.avatar());
        entity.setTitle(dto.title());
        entity.setDescription(dto.description());
    }

    /**
     * 按需创建教师账号：username 非空才建账号；返回新账号 id，未建账号时返回 null。
     */
    private Long createAccountIfRequested(InstructorDTO dto) {
        String username = normalizeText(dto.username());
        if (username == null) {
            return null;
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException("用户名已存在");
        }
        String email = normalizeText(dto.email());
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
        user.setRole("teacher");
        user.setPassword(passwordEncoder.encode(resolveInitialPassword(dto.initialPassword())));
        userMapper.insertUser(user);
        return user.getId();
    }

    /**
     * 更新时只同步 email（绝不含 password）；entity.userId 为 null（纯档案）时跳过。
     */
    private void syncEmail(Instructor entity, String rawEmail) {
        if (rawEmail == null || entity.getUserId() == null) {
            return;
        }
        String email = normalizeText(rawEmail);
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

    private static String normalizeText(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    private Instructor requireInstructor(Long id) {
        Instructor entity = id == null ? null : instructorMapper.selectById(id);
        if (entity == null) {
            throw new NotFoundException("讲师不存在");
        }
        return entity;
    }
}
