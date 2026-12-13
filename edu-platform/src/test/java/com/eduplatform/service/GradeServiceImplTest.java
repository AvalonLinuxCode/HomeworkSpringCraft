package com.eduplatform.service.impl;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.PageResult;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.ClassRankQuery;
import com.eduplatform.dto.CourseGradeQuery;
import com.eduplatform.dto.GradeEntryDTO;
import com.eduplatform.dto.TeachingCourseQuery;
import com.eduplatform.dto.YearlyAvgQuery;
import com.eduplatform.entity.Course;
import com.eduplatform.entity.Student;
import com.eduplatform.mapper.CategoryMapper;
import com.eduplatform.mapper.CourseEnrollmentMapper;
import com.eduplatform.mapper.CourseMapper;
import com.eduplatform.mapper.InstructorMapper;
import com.eduplatform.mapper.StudentMapper;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.vo.CourseAverageVO;
import com.eduplatform.vo.GradeEntryResultVO;
import com.eduplatform.vo.TeachingCourseVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ring A：教师域业务规则单元测试。不启动 Spring、不连数据库。
 *
 * <p>默认 STRICT_STUBS：每个 {@code when()} 都必须被真实调用。
 */
@ExtendWith(MockitoExtension.class)
class GradeServiceImplTest {

    @Mock
    private CourseEnrollmentMapper enrollmentMapper;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private InstructorMapper instructorMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private StudentMapper studentMapper;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private GradeServiceImpl gradeService;

    @Test
    void enterGradesRejectsForeignCourseWithoutTouchingEnrollments() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 2L));

        assertThatThrownBy(() -> gradeService.enterGrades(10L, 1L,
                dto(new GradeEntryDTO.Item(100L, BigDecimal.valueOf(90)))))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("这不是你开设的课程");

        verifyNoInteractions(enrollmentMapper, studentMapper);
    }

    @Test
    void enterGradesRejectsScoreAboveHundred() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));

        assertThatThrownBy(() -> gradeService.enterGrades(10L, 1L,
                dto(new GradeEntryDTO.Item(100L, BigDecimal.valueOf(101)))))
                .isInstanceOf(ValidationException.class)
                .hasMessage("成绩必须在 0 到 100 之间");

        verifyNoInteractions(enrollmentMapper);
    }

    @Test
    void enterGradesRejectsNegativeScore() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));

        assertThatThrownBy(() -> gradeService.enterGrades(10L, 1L,
                dto(new GradeEntryDTO.Item(100L, BigDecimal.valueOf(-1)))))
                .isInstanceOf(ValidationException.class)
                .hasMessage("成绩必须在 0 到 100 之间");

        verifyNoInteractions(enrollmentMapper);
    }

    @Test
    void enterGradesRejectsEmptyItems() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));

        assertThatThrownBy(() -> gradeService.enterGrades(10L, 1L,
                new GradeEntryDTO("2024-2025", 1, List.of())))
                .isInstanceOf(ValidationException.class)
                .hasMessage("至少需要一条成绩");

        verifyNoInteractions(enrollmentMapper);
    }

    @Test
    void enterGradesRejectsInvalidAcademicYear() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));

        assertThatThrownBy(() -> gradeService.enterGrades(10L, 1L,
                new GradeEntryDTO("2024", 1,
                        List.of(new GradeEntryDTO.Item(100L, BigDecimal.valueOf(90))))))
                .isInstanceOf(ValidationException.class)
                .hasMessage("学年格式应为 2024-2025");

        verifyNoInteractions(enrollmentMapper);
    }

    @Test
    void enterGradesWritesGradeAndReportsCreditChange() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));
        when(studentMapper.selectById(100L))
                .thenReturn(student(100L, "张三", "3.0"), student(100L, "张三", "6.0"));
        when(studentMapper.recomputeTotalCredits(eq(100L), any(BigDecimal.class))).thenReturn(1);

        GradeEntryResultVO result = gradeService.enterGrades(10L, 1L,
                dto(new GradeEntryDTO.Item(100L, BigDecimal.valueOf(90))));

        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.skipped()).isZero();
        assertThat(result.affectedStudents()).isEqualTo(1);
        assertThat(result.creditsAfter()).hasSize(1);
        assertThat(result.creditsAfter().get(0).totalCreditsBefore()).isEqualByComparingTo("3.0");
        assertThat(result.creditsAfter().get(0).totalCreditsAfter()).isEqualByComparingTo("6.0");

        ArgumentCaptor<BigDecimal> score = ArgumentCaptor.forClass(BigDecimal.class);
        ArgumentCaptor<Long> gradedBy = ArgumentCaptor.forClass(Long.class);
        verify(enrollmentMapper).upsertGrade(eq(100L), eq(10L), eq("2024-2025"), eq(1),
                score.capture(), gradedBy.capture());
        assertThat(score.getValue()).isEqualByComparingTo("90");
        assertThat(gradedBy.getValue()).isEqualTo(1L);
    }

    @Test
    void enterGradesDeduplicatesStudentsBeforeRecomputingCredits() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));
        when(studentMapper.selectById(100L))
                .thenReturn(student(100L, "张三", "0.0"), student(100L, "张三", "3.0"));
        when(studentMapper.selectById(200L))
                .thenReturn(student(200L, "李四", "0.0"), student(200L, "李四", "2.0"));
        when(studentMapper.recomputeTotalCredits(anyLong(), any(BigDecimal.class))).thenReturn(1);

        GradeEntryResultVO result = gradeService.enterGrades(10L, 1L, dto(
                new GradeEntryDTO.Item(100L, BigDecimal.valueOf(90)),
                new GradeEntryDTO.Item(100L, BigDecimal.valueOf(85)),
                new GradeEntryDTO.Item(200L, BigDecimal.valueOf(70))));

        assertThat(result.updated()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.affectedStudents()).isEqualTo(2);
        verify(studentMapper, times(2)).recomputeTotalCredits(anyLong(), any(BigDecimal.class));
        verify(enrollmentMapper, times(2)).upsertGrade(anyLong(), eq(10L), eq("2024-2025"), eq(1),
                any(BigDecimal.class), eq(1L));
    }

    @Test
    void yearlyAveragesToleratesNullAggregates() {
        when(enrollmentMapper.teacherCourseAverages(eq(1L), eq("2024-2025"), any(BigDecimal.class)))
                .thenReturn(List.of(new CourseAverageVO(10L, "Java", BigDecimal.ONE, 0L, 0L,
                        null, null, null, null)));

        List<CourseAverageVO> averages = gradeService.yearlyAverages(new YearlyAvgQuery(1L, "2024-2025"));

        assertThat(averages).hasSize(1);
        assertThat(averages.get(0).avgScore()).isNull();
        assertThat(averages.get(0).passRate()).isNull();
    }

    @Test
    void yearlyAveragesReturnsEmptyListWithoutFabricatingZeros() {
        when(enrollmentMapper.teacherCourseAverages(eq(1L), eq("2024-2025"), any(BigDecimal.class)))
                .thenReturn(List.of());

        assertThat(gradeService.yearlyAverages(new YearlyAvgQuery(1L, "2024-2025"))).isEmpty();
    }

    @Test
    void yearlyAverageQueryValidatesAcademicYearAtConstruction() {
        assertThatThrownBy(() -> new YearlyAvgQuery(1L, null))
                .isInstanceOf(ValidationException.class)
                .hasMessage("必须指定学年");
        assertThatThrownBy(() -> new YearlyAvgQuery(1L, "2024"))
                .isInstanceOf(ValidationException.class)
                .hasMessage("学年格式应为 2024-2025");
    }

    @Test
    void classRankingRequiresClassOrUnassignedFlag() {
        assertThatThrownBy(() -> new ClassRankQuery(1L, null, false, null, null, null))
                .isInstanceOf(ValidationException.class)
                .hasMessage("必须指定行政班级");
        assertThatCode(() -> new ClassRankQuery(1L, null, true, null, null, null))
                .doesNotThrowAnyException();
    }

    @Test
    void teachingCoursesToleratesNullAvgScore() {
        when(enrollmentMapper.countTeachingCourses(1L, null)).thenReturn(1L);
        when(enrollmentMapper.selectTeachingCourses(1L, null, 10, 0)).thenReturn(List.of(
                new TeachingCourseVO(10L, "Java", BigDecimal.ONE, "draft", "2024-2025", 1,
                        "周三 3-4 节", "后端", 0L, 0L, null, null)));

        PageResult<TeachingCourseVO> page = gradeService.teachingCourses(
                new TeachingCourseQuery(1L, null, null, null));

        assertThat(page.total()).isEqualTo(1);
        assertThat(page.records()).hasSize(1);
        assertThat(page.records().get(0).avgScore()).isNull();
    }

    @Test
    void courseGradesRejectsForeignCourseBeforeQueryingEnrollments() {
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 2L));

        assertThatThrownBy(() -> gradeService.courseGrades(10L,
                new CourseGradeQuery(1L, null, false, null, null)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("这不是你开设的课程");

        verifyNoInteractions(enrollmentMapper);
    }

    @Test
    void cancelTeachingCourseArchivesOwnedPublishedCourse() {
        when(courseMapper.archiveByIdAndInstructor(10L, 1L)).thenReturn(1);

        gradeService.cancelTeachingCourse(10L, 1L);

        verify(courseMapper).archiveByIdAndInstructor(10L, 1L);
        verify(courseMapper, never()).selectById(anyLong());
    }

    @Test
    void cancelTeachingCourseRejectsForeignCourse() {
        when(courseMapper.archiveByIdAndInstructor(10L, 1L)).thenReturn(0);
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 2L));

        assertThatThrownBy(() -> gradeService.cancelTeachingCourse(10L, 1L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("这不是你开设的课程");
    }

    @Test
    void cancelTeachingCourseRejectsCourseNotPublished() {
        when(courseMapper.archiveByIdAndInstructor(10L, 1L)).thenReturn(0);
        when(courseMapper.selectById(10L)).thenReturn(course(10L, 1L));

        assertThatThrownBy(() -> gradeService.cancelTeachingCourse(10L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("课程未处于已开设状态，无法取消");
    }

    private static Course course(long id, long instructorId) {
        Course course = new Course();
        course.setId(id);
        course.setInstructorId(instructorId);
        return course;
    }

    private static Student student(long id, String name, String totalCredits) {
        Student student = new Student();
        student.setId(id);
        student.setName(name);
        student.setTotalCredits(totalCredits == null ? null : new BigDecimal(totalCredits));
        return student;
    }

    private static GradeEntryDTO dto(GradeEntryDTO.Item... items) {
        return new GradeEntryDTO("2024-2025", 1, List.of(items));
    }
}
