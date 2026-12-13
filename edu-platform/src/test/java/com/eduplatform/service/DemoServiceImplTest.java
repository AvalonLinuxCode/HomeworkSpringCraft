package com.eduplatform.service;

import com.eduplatform.common.ValidationException;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.impl.DemoServiceImpl;
import com.eduplatform.vo.DemoAccountVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ring A：演示态候选账号的角色白名单与分派，以及学年下拉的委托关系。
 */
@ExtendWith(MockitoExtension.class)
class DemoServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private CourseEnrollmentMapper courseEnrollmentMapper;

    @InjectMocks
    private DemoServiceImpl demoService;

    @Test
    void accountsDispatchesAdmin() {
        List<DemoAccountVO> rows = List.of(new DemoAccountVO(1L, 1L, "admin", "管理员"));
        when(userMapper.selectAdminAccounts()).thenReturn(rows);

        assertThat(demoService.accounts("admin")).containsExactlyElementsOf(rows);

        verify(userMapper).selectAdminAccounts();
        verifyNoInteractions(courseEnrollmentMapper);
    }

    @Test
    void accountsDispatchesTeacher() {
        List<DemoAccountVO> rows = List.of(new DemoAccountVO(1L, 2L, "Teacher One", "teacher01"));
        when(userMapper.selectTeacherAccounts()).thenReturn(rows);

        assertThat(demoService.accounts("teacher")).containsExactlyElementsOf(rows);

        verify(userMapper).selectTeacherAccounts();
        verifyNoInteractions(courseEnrollmentMapper);
    }

    @Test
    void accountsDispatchesStudent() {
        List<DemoAccountVO> rows = List.of(new DemoAccountVO(1L, 4L, "李同学", "student01"));
        when(userMapper.selectStudentAccounts()).thenReturn(rows);

        assertThat(demoService.accounts("student")).containsExactlyElementsOf(rows);

        verify(userMapper).selectStudentAccounts();
        verifyNoInteractions(courseEnrollmentMapper);
    }

    @Test
    void invalidRoleIsRejectedBeforeQuerying() {
        assertThatThrownBy(() -> demoService.accounts("root"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("身份只能是 admin / teacher / student");

        verifyNoInteractions(userMapper);
        verifyNoInteractions(courseEnrollmentMapper);
    }

    @Test
    void academicYearsDelegatesToEnrollmentMapper() {
        List<String> years = List.of("2025-2026", "2024-2025");
        when(courseEnrollmentMapper.selectDistinctAcademicYears()).thenReturn(years);

        assertThat(demoService.academicYears()).containsExactly("2025-2026", "2024-2025");

        verify(courseEnrollmentMapper).selectDistinctAcademicYears();
        verifyNoInteractions(userMapper);
    }
}
