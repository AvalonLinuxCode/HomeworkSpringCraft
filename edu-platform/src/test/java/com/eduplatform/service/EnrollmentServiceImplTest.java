package com.eduplatform.service;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.dto.EnrollmentDTO;
import com.eduplatform.entity.Course;
import com.eduplatform.entity.CourseEnrollment;
import com.eduplatform.entity.Student;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.service.impl.EnrollmentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Ring A：学生选课域业务规则单元测试。不启动 Spring、不连数据库，Mockito 默认 STRICT_STUBS。
 */
@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    @Mock
    private CourseEnrollmentMapper enrollmentMapper;

    @Mock
    private StudentMapper studentMapper;

    @Mock
    private CourseMapper courseMapper;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    // ---------- 选课 ----------

    @Test
    void enrollDraftCourseRejected() {
        when(studentMapper.selectById(1L)).thenReturn(student(1L));
        when(courseMapper.selectById(2L)).thenReturn(course("draft", "2024-2025", 1));

        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollmentDTO(1L, 2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该课程未开放选课");
        verify(enrollmentMapper, never()).insertEnrollment(any());
    }

    @Test
    void enrollCourseWithoutAcademicYearRejected() {
        when(studentMapper.selectById(1L)).thenReturn(student(1L));
        when(courseMapper.selectById(2L)).thenReturn(course("published", null, 1));

        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollmentDTO(1L, 2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该课程未设置开课学年，无法选课");
        verify(enrollmentMapper, never()).insertEnrollment(any());
    }

    @Test
    void enrollDuplicateRejectedWithoutWriting() {
        when(studentMapper.selectById(1L)).thenReturn(student(1L));
        when(courseMapper.selectById(2L)).thenReturn(course("published", "2024-2025", 1));
        when(enrollmentMapper.countActiveByStudentAndCourse(1L, 2L)).thenReturn(1L);

        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollmentDTO(1L, 2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("已选修该课程");
        verify(enrollmentMapper, never()).reviveEnrollment(anyLong(), anyLong(), anyString(), anyInt());
        verify(enrollmentMapper, never()).insertEnrollment(any());
    }

    @Test
    void enrollRevivesHistoricalDroppedRow() {
        when(studentMapper.selectById(1L)).thenReturn(student(1L));
        when(courseMapper.selectById(2L)).thenReturn(course("published", "2024-2025", 2));
        when(enrollmentMapper.countActiveByStudentAndCourse(1L, 2L)).thenReturn(0L);
        when(enrollmentMapper.selectOne(any())).thenReturn(enrollment(99L, 1L, "dropped", null));
        when(enrollmentMapper.reviveEnrollment(1L, 2L, "2024-2025", 2)).thenReturn(1);

        Long enrollmentId = enrollmentService.enroll(new EnrollmentDTO(1L, 2L));

        assertThat(enrollmentId).isEqualTo(99L);
        verify(enrollmentMapper).reviveEnrollment(1L, 2L, "2024-2025", 2);
        verify(enrollmentMapper, never()).insertEnrollment(any());
    }

    @Test
    void enrollTranslatesIntegrityViolationToBusiness400() {
        when(studentMapper.selectById(1L)).thenReturn(student(1L));
        when(courseMapper.selectById(2L)).thenReturn(course("published", "2024-2025", 1));
        when(enrollmentMapper.countActiveByStudentAndCourse(1L, 2L)).thenReturn(0L);
        when(enrollmentMapper.insertEnrollment(any()))
                .thenThrow(new DataIntegrityViolationException("uk_enrollment"));

        assertThatThrownBy(() -> enrollmentService.enroll(new EnrollmentDTO(1L, 2L)))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.statusCode()).isEqualTo(400);
                    assertThat(ex.getMessage()).isEqualTo("已选修该课程");
                });
    }

    // ---------- 退选 ----------

    @Test
    void dropMissingEnrollmentRejectedAsNotFound() {
        when(enrollmentMapper.dropGuard(9L, 1L)).thenReturn(0);

        assertThatThrownBy(() -> enrollmentService.drop(9L, 1L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("选课记录不存在");
    }

    @Test
    void dropAlreadyDroppedRejected() {
        when(enrollmentMapper.dropGuard(9L, 1L)).thenReturn(0);
        when(enrollmentMapper.selectById(9L)).thenReturn(enrollment(9L, 1L, "dropped", null));

        assertThatThrownBy(() -> enrollmentService.drop(9L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该课程已退选，无需重复操作");
    }

    @Test
    void dropGradedEnrollmentRejected() {
        when(enrollmentMapper.dropGuard(9L, 1L)).thenReturn(0);
        when(enrollmentMapper.selectById(9L))
                .thenReturn(enrollment(9L, 1L, "completed", new BigDecimal("88")));

        assertThatThrownBy(() -> enrollmentService.drop(9L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("该课程已有成绩，无法退选");
    }

    @Test
    void dropOthersEnrollmentForbidden() {
        when(enrollmentMapper.dropGuard(9L, 1L)).thenReturn(0);
        when(enrollmentMapper.selectById(9L)).thenReturn(enrollment(9L, 2L, "enrolled", null));

        assertThatThrownBy(() -> enrollmentService.drop(9L, 1L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("这不是你的选课记录");
    }

    @Test
    void dropSuccessRecomputesCreditsOnce() {
        when(enrollmentMapper.dropGuard(9L, 1L)).thenReturn(1);

        enrollmentService.drop(9L, 1L);

        verify(studentMapper, times(1))
                .recomputeTotalCredits(1L, EnrollmentServiceImpl.PASS_SCORE_THRESHOLD);
    }

    // ---------- 口径常量 ----------

    @Test
    void passScoreThresholdIsSixty() {
        assertThat(EnrollmentServiceImpl.PASS_SCORE_THRESHOLD).isEqualByComparingTo("60");
    }

    // ---------- 测试夹具 ----------

    private static Student student(Long id) {
        Student entity = new Student();
        entity.setId(id);
        return entity;
    }

    private static Course course(String status, String academicYear, Integer term) {
        Course entity = new Course();
        entity.setId(2L);
        entity.setStatus(status);
        entity.setAcademicYear(academicYear);
        entity.setTerm(term);
        return entity;
    }

    private static CourseEnrollment enrollment(Long id, Long studentId, String status, BigDecimal score) {
        CourseEnrollment entity = new CourseEnrollment();
        entity.setId(id);
        entity.setStudentId(studentId);
        entity.setStatus(status);
        entity.setScore(score);
        return entity;
    }
}
