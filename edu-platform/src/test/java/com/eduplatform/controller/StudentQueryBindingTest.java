package com.eduplatform.controller;

import com.eduplatform.common.ForbiddenException;
import com.eduplatform.common.GlobalExceptionHandler;
import com.eduplatform.controller.student.StudentSelfController;
import com.eduplatform.service.EnrollmentService;
import com.eduplatform.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ring A：学生工作区接口的 HTTP 语义（standalone MockMvc + 真实 {@link GlobalExceptionHandler}）。
 *
 * <p>钉住：缺必填身份参数 → 400、非法选课状态 → 400 白名单文案、越权退选 → 403。
 */
class StudentQueryBindingTest {

    private StudentService studentService;
    private EnrollmentService enrollmentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        studentService = mock(StudentService.class);
        enrollmentService = mock(EnrollmentService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new StudentSelfController(studentService, enrollmentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingStudentIdReturns400() throws Exception {
        mockMvc.perform(get("/api/student/profile"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void invalidEnrollmentStatusReturns400() throws Exception {
        mockMvc.perform(get("/api/student/enrollments")
                        .param("studentId", "1")
                        .param("status", "bogus"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("选课状态")));
    }

    @Test
    void droppingSomeoneElsesEnrollmentReturns403() throws Exception {
        doThrow(new ForbiddenException("这不是你的选课记录"))
                .when(enrollmentService).drop(eq(5L), eq(2L));

        mockMvc.perform(delete("/api/student/enrollments/5").param("studentId", "2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("这不是你的选课记录"));
    }
}
