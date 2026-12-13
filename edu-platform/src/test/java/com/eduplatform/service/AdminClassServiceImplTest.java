package com.eduplatform.service;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.AdminClassDTO;
import com.eduplatform.entity.AdminClass;
import com.eduplatform.mapper.AdminClassMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.service.impl.AdminClassServiceImpl;
import com.eduplatform.vo.AdminClassVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ring A：行政班级业务规则单元测试。不启动 Spring、不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class AdminClassServiceImplTest {

    @Mock
    private AdminClassMapper adminClassMapper;

    @Mock
    private StudentMapper studentMapper;

    @Mock
    private InstructorMapper instructorMapper;

    @InjectMocks
    private AdminClassServiceImpl adminClassService;

    @Test
    void listDelegatesToMapper() {
        AdminClassVO vo = new AdminClassVO(1L, "计算机 2401", 2024, "计算机科学与技术", 1L, "张老师", 5L);
        when(adminClassMapper.selectAllWithCount()).thenReturn(List.of(vo));

        List<AdminClassVO> result = adminClassService.list();

        assertThat(result).containsExactly(vo);
    }

    @Test
    void getByIdWithUnknownIdThrowsNotFound() {
        when(adminClassMapper.selectVoById(99L)).thenReturn(null);

        assertThatThrownBy(() -> adminClassService.getById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("班级不存在");
    }

    @Test
    void createTrimsNameAndMajor() {
        when(adminClassMapper.countByName("计算机 2401", null)).thenReturn(0L);
        when(adminClassMapper.insert(any(AdminClass.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, AdminClass.class).setId(7L);
            return 1;
        });

        Long id = adminClassService.create(new AdminClassDTO("  计算机 2401  ", 2024,
                "  计算机科学与技术  ", null));

        assertThat(id).isEqualTo(7L);
        ArgumentCaptor<AdminClass> captor = ArgumentCaptor.forClass(AdminClass.class);
        verify(adminClassMapper).insert(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("计算机 2401");
        assertThat(captor.getValue().getMajor()).isEqualTo("计算机科学与技术");
        assertThat(captor.getValue().getGradeYear()).isEqualTo(2024);
    }

    @Test
    void createWithBlankNameThrowsValidation() {
        assertThatThrownBy(() -> adminClassService.create(new AdminClassDTO("   ", 2024, null, null)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("班级名称不能为空");

        verifyNoInteractions(adminClassMapper);
    }

    @Test
    void createWithDuplicateNameRejectsBeforeInsert() {
        when(adminClassMapper.countByName("计算机 2401", null)).thenReturn(1L);

        assertThatThrownBy(() -> adminClassService.create(new AdminClassDTO("计算机 2401", 2024, null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("班级名称已存在");

        verify(adminClassMapper, never()).insert(any(AdminClass.class));
    }

    @Test
    void createWithUnknownHeadTeacherThrowsNotFound() {
        when(adminClassMapper.countByName("计算机 2401", null)).thenReturn(0L);
        when(instructorMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> adminClassService.create(new AdminClassDTO("计算机 2401", 2024, null, 99L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("班主任不存在");

        verify(adminClassMapper, never()).insert(any(AdminClass.class));
    }

    @Test
    void updateWritesNullOptionalFields() {
        when(adminClassMapper.selectById(5L)).thenReturn(adminClass(5L, "计算机 2401"));
        when(adminClassMapper.countByName("计算机 2401", 5L)).thenReturn(0L);

        adminClassService.update(5L, new AdminClassDTO("计算机 2401", null, null, null));

        ArgumentCaptor<AdminClass> captor = ArgumentCaptor.forClass(AdminClass.class);
        verify(adminClassMapper).updateById(captor.capture());
        AdminClass saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(5L);
        assertThat(saved.getGradeYear()).isNull();
        assertThat(saved.getMajor()).isNull();
        assertThat(saved.getHeadTeacherId()).isNull();
    }

    @Test
    void deleteWithStudentsRejectsAndSkipsDelete() {
        when(adminClassMapper.selectById(5L)).thenReturn(adminClass(5L, "计算机 2401"));
        when(studentMapper.countByClassId(5L)).thenReturn(3L);

        assertThatThrownBy(() -> adminClassService.delete(5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("3")
                .hasMessageContaining("无法删除");

        verify(adminClassMapper, never()).deleteById(anyLong());
    }

    @Test
    void deleteWithoutStudentsDeletesRow() {
        when(adminClassMapper.selectById(5L)).thenReturn(adminClass(5L, "计算机 2401"));
        when(studentMapper.countByClassId(5L)).thenReturn(0L);
        when(adminClassMapper.deleteById(5L)).thenReturn(1);

        adminClassService.delete(5L);

        verify(adminClassMapper).deleteById(5L);
    }

    @Test
    void deleteByIdReturningZeroThrowsNotFound() {
        when(adminClassMapper.selectById(5L)).thenReturn(adminClass(5L, "计算机 2401"));
        when(studentMapper.countByClassId(5L)).thenReturn(0L);
        when(adminClassMapper.deleteById(5L)).thenReturn(0);

        assertThatThrownBy(() -> adminClassService.delete(5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("班级不存在");
    }

    private static AdminClass adminClass(Long id, String name) {
        AdminClass entity = new AdminClass();
        entity.setId(id);
        entity.setName(name);
        return entity;
    }
}
