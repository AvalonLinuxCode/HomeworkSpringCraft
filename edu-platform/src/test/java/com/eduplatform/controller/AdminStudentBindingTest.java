package com.eduplatform.controller;

import com.eduplatform.common.GlobalExceptionHandler;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.PageResult;
import com.eduplatform.controller.admin.StudentAdminController;
import com.eduplatform.dto.StudentQuery;
import com.eduplatform.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ring A：管理员学生名单接口的 HTTP 绑定语义（standalone MockMvc + 真实参数绑定 +
 * 真实 {@link GlobalExceptionHandler}，服务层 mock，不启动 Spring、不连数据库）。
 *
 * <p>钉住消费者可见的契约：分页缺省走 1/10、超限收敛到 100、类型不匹配回 400 而不是 500、
 * 资源不存在回 404。
 */
class AdminStudentBindingTest {

    private StudentService studentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        studentService = mock(StudentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new StudentAdminController(studentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        when(studentService.list(any())).thenReturn(new PageResult<>(0, List.of()));
    }

    @Test
    void defaultsPageNumAndPageSize() throws Exception {
        mockMvc.perform(get("/api/admin/students")).andExpect(status().isOk());

        ArgumentCaptor<StudentQuery> captor = ArgumentCaptor.forClass(StudentQuery.class);
        verify(studentService).list(captor.capture());
        assertThat(captor.getValue().pageNum()).isEqualTo(1);
        assertThat(captor.getValue().pageSize()).isEqualTo(10);
    }

    @Test
    void pageSizeIsClampedToMax() throws Exception {
        mockMvc.perform(get("/api/admin/students").param("pageSize", "999"))
                .andExpect(status().isOk());

        ArgumentCaptor<StudentQuery> captor = ArgumentCaptor.forClass(StudentQuery.class);
        verify(studentService).list(captor.capture());
        assertThat(captor.getValue().pageSize()).isEqualTo(StudentQuery.MAX_PAGE_SIZE);
    }

    @Test
    void nonNumericEnrollmentYearReturns400() throws Exception {
        mockMvc.perform(get("/api/admin/students").param("enrollmentYear", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void missingStudentReturns404() throws Exception {
        when(studentService.getById(99L)).thenThrow(new NotFoundException("学生不存在"));

        mockMvc.perform(get("/api/admin/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("学生不存在"));
    }
}
