package com.eduplatform.controller;

import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.GlobalExceptionHandler;
import com.eduplatform.common.PageResult;
import com.eduplatform.controller.teacher.TeacherGradeController;
import com.eduplatform.controller.teacher.TeacherSelfController;
import com.eduplatform.dto.TeachingCourseQuery;
import com.eduplatform.service.AdminClassService;
import com.eduplatform.service.GradeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ring A：教师工作区接口的 HTTP 语义（standalone MockMvc + 真实 {@link GlobalExceptionHandler}）。
 *
 * <p>钉住：分页缺省 1/10、非法课程状态 → 400、班级排名缺目标 → 400、越权取消开课 → 403。
 */
class TeacherQueryBindingTest {

    private GradeService gradeService;
    private AdminClassService adminClassService;
    private MockMvc selfMvc;
    private MockMvc gradeMvc;

    @BeforeEach
    void setUp() {
        gradeService = mock(GradeService.class);
        adminClassService = mock(AdminClassService.class);
        GlobalExceptionHandler advice = new GlobalExceptionHandler();
        selfMvc = MockMvcBuilders
                .standaloneSetup(new TeacherSelfController(gradeService, adminClassService))
                .setControllerAdvice(advice)
                .build();
        gradeMvc = MockMvcBuilders
                .standaloneSetup(new TeacherGradeController(gradeService))
                .setControllerAdvice(advice)
                .build();
        when(gradeService.teachingCourses(any())).thenReturn(new PageResult<>(0, List.of()));
    }

    @Test
    void defaultsTeachingCourseQueryPaging() throws Exception {
        selfMvc.perform(get("/api/teacher/courses").param("instructorId", "1"))
                .andExpect(status().isOk());

        ArgumentCaptor<TeachingCourseQuery> captor = ArgumentCaptor.forClass(TeachingCourseQuery.class);
        verify(gradeService).teachingCourses(captor.capture());
        assertThat(captor.getValue().pageNum()).isEqualTo(1);
        assertThat(captor.getValue().pageSize()).isEqualTo(10);
    }

    @Test
    void invalidTeachingCourseStatusReturns400() throws Exception {
        selfMvc.perform(get("/api/teacher/courses")
                        .param("instructorId", "1")
                        .param("status", "bogus"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void classRankingWithoutClassOrUnassignedReturns400() throws Exception {
        gradeMvc.perform(get("/api/teacher/class-rankings").param("instructorId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("必须指定行政班级"));
    }

    @Test
    void cancellingSomeoneElsesCourseReturns403() throws Exception {
        doThrow(new ForbiddenException("这不是你开设的课程"))
                .when(gradeService).cancelTeachingCourse(eq(1L), eq(2L));

        selfMvc.perform(post("/api/teacher/courses/1/cancel").param("instructorId", "2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("这不是你开设的课程"));
    }
}
