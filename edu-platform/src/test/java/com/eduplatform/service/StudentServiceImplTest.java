package com.eduplatform.service;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.dto.StudentDTO;
import com.eduplatform.dto.StudentQuery;
import com.eduplatform.entity.Student;
import com.eduplatform.entity.User;
import com.eduplatform.mapper.AdminClassMapper;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.impl.StudentServiceImpl;
import com.eduplatform.vo.StudentVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ring A：学生学籍业务规则单元测试。不启动 Spring、不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceImplTest {

    @Mock
    private StudentMapper studentMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AdminClassMapper adminClassMapper;

    @Mock
    private CourseEnrollmentMapper courseEnrollmentMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private StudentServiceImpl studentService;

    @Test
    void createWithAccountPersistsUserThenStudentAndBackfillsUserId() {
        when(studentMapper.countByStudentNo("S001", null)).thenReturn(0L);
        when(passwordEncoder.encode("123456")).thenReturn("$2a$10$encoded");
        when(userMapper.insertUser(any(User.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, User.class).setId(21L);
            return 1;
        });
        when(studentMapper.insert(any(Student.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Student.class).setId(31L);
            return 1;
        });

        Long id = studentService.create(new StudentDTO(" S001 ", " 张三 ", "男", null, 2024,
                "13800000000", "stu001", "s@x.com", null));

        assertThat(id).isEqualTo(31L);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insertUser(userCaptor.capture());
        assertThat(userCaptor.getValue().getUsername()).isEqualTo("stu001");
        assertThat(userCaptor.getValue().getRole()).isEqualTo("student");
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("$2a$10$encoded");

        ArgumentCaptor<Student> studentCaptor = ArgumentCaptor.forClass(Student.class);
        verify(studentMapper).insert(studentCaptor.capture());
        Student saved = studentCaptor.getValue();
        assertThat(saved.getStudentNo()).isEqualTo("S001");
        assertThat(saved.getName()).isEqualTo("张三");
        assertThat(saved.getUserId()).isEqualTo(21L);
        assertThat(saved.getEnrollmentYear()).isEqualTo(2024);
    }

    @Test
    void createWithDuplicateStudentNoRejectsBeforeAnyWrite() {
        when(studentMapper.countByStudentNo("S001", null)).thenReturn(1L);

        assertThatThrownBy(() -> studentService.create(new StudentDTO("S001", "张三", null, null,
                null, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("学号已存在");

        verify(studentMapper, never()).insert(any(Student.class));
        verifyNoInteractions(userMapper);
    }

    @Test
    void createWithDuplicateUsernameRejectsBeforeInsert() {
        when(studentMapper.countByStudentNo("S001", null)).thenReturn(0L);
        when(userMapper.selectByUsername("stu001")).thenReturn(new User());

        assertThatThrownBy(() -> studentService.create(new StudentDTO("S001", "张三", null, null,
                null, null, "stu001", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名已存在");

        verify(userMapper, never()).insertUser(any(User.class));
        verify(studentMapper, never()).insert(any(Student.class));
    }

    @Test
    void createWithDuplicateEmailRejectsBeforeInsert() {
        when(studentMapper.countByStudentNo("S001", null)).thenReturn(0L);
        when(userMapper.selectByEmail("s@x.com")).thenReturn(new User());

        assertThatThrownBy(() -> studentService.create(new StudentDTO("S001", "张三", null, null,
                null, null, "stu001", "s@x.com", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("邮箱已被使用");

        verify(userMapper, never()).insertUser(any(User.class));
        verify(studentMapper, never()).insert(any(Student.class));
    }

    @Test
    void createWithUnknownClassThrowsNotFound() {
        when(studentMapper.countByStudentNo("S001", null)).thenReturn(0L);
        when(adminClassMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> studentService.create(new StudentDTO("S001", "张三", null, 99L,
                null, null, null, null, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("班级不存在");

        verify(studentMapper, never()).insert(any(Student.class));
    }

    @Test
    void updateWithNullClassIdWritesNullToEntity() {
        when(studentMapper.selectById(5L)).thenReturn(student(5L, "S001", "张三"));
        when(studentMapper.countByStudentNo("S001", 5L)).thenReturn(0L);

        studentService.update(5L, new StudentDTO("S001", "张三", null, null, null,
                null, null, null, null));

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentMapper).updateById(captor.capture());
        Student saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(5L);
        assertThat(saved.getClassId()).isNull();
        assertThat(saved.getGender()).isNull();
        assertThat(saved.getEnrollmentYear()).isNull();
        assertThat(saved.getPhone()).isNull();
    }

    @Test
    void deleteWithEnrollmentsRejectsAndSkipsDelete() {
        when(studentMapper.selectById(5L)).thenReturn(student(5L, "S001", "张三"));
        when(courseEnrollmentMapper.countActiveEnrollments(5L)).thenReturn(2L);

        assertThatThrownBy(() -> studentService.delete(5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2")
                .hasMessageContaining("无法删除");

        verify(studentMapper, never()).deleteById(anyLong());
        verify(userMapper, never()).deleteById(anyLong());
    }

    @Test
    void deleteWithoutEnrollmentsDeletesStudentAndLinkedAccount() {
        Student entity = student(5L, "S001", "张三");
        entity.setUserId(21L);
        when(studentMapper.selectById(5L)).thenReturn(entity);
        when(courseEnrollmentMapper.countActiveEnrollments(5L)).thenReturn(0L);
        when(studentMapper.deleteById(5L)).thenReturn(1);

        studentService.delete(5L);

        verify(studentMapper).deleteById(5L);
        verify(userMapper).deleteById(21L);
    }

    @Test
    void deleteByIdReturningZeroThrowsNotFound() {
        Student entity = student(5L, "S001", "张三");
        when(studentMapper.selectById(5L)).thenReturn(entity);
        when(courseEnrollmentMapper.countActiveEnrollments(5L)).thenReturn(0L);
        when(studentMapper.deleteById(5L)).thenReturn(0);

        assertThatThrownBy(() -> studentService.delete(5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("学生不存在");

        verify(userMapper, never()).deleteById(anyLong());
    }

    @Test
    void listUsesNormalizedQueryForOffset() {
        when(studentMapper.countStudents(null, null, null)).thenReturn(11L);
        when(studentMapper.selectStudents(null, null, null, 10, 10)).thenReturn(List.of());

        PageResult<StudentVO> page = studentService.list(new StudentQuery(null, null, null, 2, 10));

        assertThat(page.total()).isEqualTo(11L);
        assertThat(page.records()).isEmpty();
        verify(studentMapper).selectStudents(null, null, null, 10, 10);
    }

    @Test
    void listShortCircuitsWhenNoRows() {
        when(studentMapper.countStudents(null, null, null)).thenReturn(0L);

        PageResult<StudentVO> page = studentService.list(new StudentQuery(null, null, null, 1, 10));

        assertThat(page.total()).isZero();
        assertThat(page.records()).isEmpty();
        verify(studentMapper, never()).selectStudents(any(), any(), any(), anyInt(), anyInt());
    }

    private static Student student(Long id, String studentNo, String name) {
        Student entity = new Student();
        entity.setId(id);
        entity.setStudentNo(studentNo);
        entity.setName(name);
        return entity;
    }
}
