package com.eduplatform.service.impl;

import com.eduplatform.common.ValidationException;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.DemoService;
import com.eduplatform.vo.DemoAccountVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * 演示态支撑实现：登录页三身份候选账号与学年下拉。
 *
 * <p>只读，不返回任何口令信息。角色白名单在进入 mapper 之前校验。
 */
@Service
public class DemoServiceImpl implements DemoService {

    private static final Set<String> ROLES = Set.of("admin", "teacher", "student");
    private static final String INVALID_ROLE_MESSAGE = "身份只能是 admin / teacher / student";

    private final UserMapper userMapper;
    private final CourseEnrollmentMapper courseEnrollmentMapper;

    public DemoServiceImpl(UserMapper userMapper, CourseEnrollmentMapper courseEnrollmentMapper) {
        this.userMapper = userMapper;
        this.courseEnrollmentMapper = courseEnrollmentMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DemoAccountVO> accounts(String role) {
        if (role == null || !ROLES.contains(role)) {
            throw new ValidationException(INVALID_ROLE_MESSAGE);
        }
        return switch (role) {
            case "admin" -> userMapper.selectAdminAccounts();
            case "teacher" -> userMapper.selectTeacherAccounts();
            default -> userMapper.selectStudentAccounts();
        };
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> academicYears() {
        // SQL 归属 CourseEnrollmentMapper.xml（选课表 ∪ 课程表，倒序）。
        return courseEnrollmentMapper.selectDistinctAcademicYears();
    }
}
