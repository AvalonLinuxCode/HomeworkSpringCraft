package com.eduplatform.service.impl;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.AdminClassDTO;
import com.eduplatform.entity.AdminClass;
import com.eduplatform.mapper.AdminClassMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.service.AdminClassService;
import com.eduplatform.vo.AdminClassVO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 行政班级服务实现：管理员 CRUD；教师端班级下拉复用 {@link #list()}。
 *
 * <p>班级名是业务唯一键，先在 Service 层判重把冲突翻译成 400；删除前用学生数守卫，
 * 并发窗口由 {@link DataIntegrityViolationException} 兜底，绝不让外键异常冒成 500。
 */
@Service
public class AdminClassServiceImpl implements AdminClassService {

    private static final int MAX_NAME_LENGTH = 50;
    private static final int MAX_MAJOR_LENGTH = 100;
    private static final int MIN_GRADE_YEAR = 1949;
    private static final int MAX_GRADE_YEAR = 2999;

    private final AdminClassMapper adminClassMapper;
    private final StudentMapper studentMapper;
    private final InstructorMapper instructorMapper;

    public AdminClassServiceImpl(AdminClassMapper adminClassMapper,
                                 StudentMapper studentMapper,
                                 InstructorMapper instructorMapper) {
        this.adminClassMapper = adminClassMapper;
        this.studentMapper = studentMapper;
        this.instructorMapper = instructorMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminClassVO> list() {
        return adminClassMapper.selectAllWithCount();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminClassVO getById(Long id) {
        AdminClassVO vo = id == null ? null : adminClassMapper.selectVoById(id);
        if (vo == null) {
            throw new NotFoundException("班级不存在");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(AdminClassDTO dto) {
        String name = requireName(dto.name());
        if (adminClassMapper.countByName(name, null) > 0) {
            throw new BusinessException("班级名称已存在");
        }
        requireHeadTeacher(dto.headTeacherId());

        AdminClass entity = new AdminClass();
        apply(dto, entity);
        try {
            adminClassMapper.insert(entity);
        } catch (DataIntegrityViolationException e) {
            // 并发窗口：判重通过但插入时撞 UNIQUE / 班主任外键
            throw new BusinessException("班级名称已存在");
        }
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AdminClassDTO dto) {
        AdminClass entity = requireClass(id);
        String name = requireName(dto.name());
        if (adminClassMapper.countByName(name, id) > 0) {
            throw new BusinessException("班级名称已存在");
        }
        requireHeadTeacher(dto.headTeacherId());

        apply(dto, entity);
        try {
            adminClassMapper.updateById(entity);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("班级名称已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireClass(id);
        long students = studentMapper.countByClassId(id);
        if (students > 0) {
            throw new BusinessException("该班级下存在 " + students + " 名学生，无法删除");
        }
        try {
            if (adminClassMapper.deleteById(id) == 0) {
                throw new NotFoundException("班级不存在");
            }
        } catch (DataIntegrityViolationException e) {
            // 并发窗口：count 通过但 delete 时被学生外键拦截
            throw new BusinessException("该班级下存在学生，无法删除");
        }
    }

    private AdminClass requireClass(Long id) {
        AdminClass entity = id == null ? null : adminClassMapper.selectById(id);
        if (entity == null) {
            throw new NotFoundException("班级不存在");
        }
        return entity;
    }

    private void requireHeadTeacher(Long headTeacherId) {
        if (headTeacherId != null && instructorMapper.selectById(headTeacherId) == null) {
            throw new NotFoundException("班主任不存在");
        }
    }

    private static void apply(AdminClassDTO dto, AdminClass entity) {
        entity.setName(requireName(dto.name()));
        entity.setGradeYear(requireGradeYear(dto.gradeYear()));
        entity.setMajor(requireMajor(dto.major()));
        entity.setHeadTeacherId(dto.headTeacherId());
    }

    private static String requireName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("班级名称不能为空");
        }
        String name = raw.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("班级名称不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }
        return name;
    }

    private static Integer requireGradeYear(Integer gradeYear) {
        if (gradeYear != null && (gradeYear < MIN_GRADE_YEAR || gradeYear > MAX_GRADE_YEAR)) {
            throw new ValidationException("入学年份必须在 " + MIN_GRADE_YEAR + " 到 " + MAX_GRADE_YEAR + " 之间");
        }
        return gradeYear;
    }

    private static String requireMajor(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String major = raw.trim();
        if (major.length() > MAX_MAJOR_LENGTH) {
            throw new ValidationException("专业名称不能超过 " + MAX_MAJOR_LENGTH + " 个字符");
        }
        return major;
    }
}
