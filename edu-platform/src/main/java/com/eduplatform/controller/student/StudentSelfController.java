package com.eduplatform.controller.student;

import com.eduplatform.common.PageResult;
import com.eduplatform.common.Result;
import com.eduplatform.dto.CatalogQuery;
import com.eduplatform.dto.EnrollmentDTO;
import com.eduplatform.dto.EnrollmentQuery;
import com.eduplatform.dto.ScoreQuery;
import com.eduplatform.service.EnrollmentService;
import com.eduplatform.service.StudentService;
import com.eduplatform.vo.CatalogCourseVO;
import com.eduplatform.vo.EnrollmentVO;
import com.eduplatform.vo.StudentProfileVO;
import com.eduplatform.vo.StudentScoreSheetVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生个人中心：学籍档案、选课与退选、可选课程目录与成绩册。
 *
 * <p><b>演示态无鉴权</b>：身份由客户端显式携带的 {@code studentId} 表示，服务端仍做归属校验
 * （退选他人记录返回 403），但不属于安全设计——客户端可以伪造身份。
 */
@Tag(name = "学生-个人中心", description = "学籍档案、选课退选、可选课程目录与成绩册")
@RestController
@RequestMapping("/api/student")
public class StudentSelfController {

    private final StudentService studentService;
    private final EnrollmentService enrollmentService;

    public StudentSelfController(StudentService studentService, EnrollmentService enrollmentService) {
        this.studentService = studentService;
        this.enrollmentService = enrollmentService;
    }

    @Operation(summary = "学生个人中心", description = "含已修总学分与选课/完成计数；学生不存在返回 404")
    @GetMapping("/profile")
    public Result<StudentProfileVO> profile(@RequestParam Long studentId) {
        return Result.success(studentService.profile(studentId));
    }

    @Operation(summary = "我的选课记录", description = "含 dropped 历史；status 白名单 enrolled/completed/dropped")
    @GetMapping("/enrollments")
    public Result<PageResult<EnrollmentVO>> enrollments(
            @RequestParam Long studentId,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(enrollmentService.list(
                new EnrollmentQuery(studentId, academicYear, status, pageNum, pageSize)));
    }

    @Operation(summary = "可选课程目录", description = "服务端强制只返回已上架课程；enrolled 标记是否已选")
    @GetMapping("/course-catalog")
    public Result<PageResult<CatalogCourseVO>> catalog(
            @RequestParam Long studentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(enrollmentService.catalog(
                new CatalogQuery(studentId, keyword, categoryId, pageNum, pageSize)));
    }

    @Operation(summary = "选课", description = "学年/学期由服务端从课程快照；历史退选记录自动复活")
    @PostMapping("/enrollments")
    public Result<Long> enroll(@RequestBody EnrollmentDTO dto) {
        return Result.success(enrollmentService.enroll(dto));
    }

    @Operation(summary = "退选", description = "仅本人、未录分的在选记录可退；成功后重算已修总学分")
    @DeleteMapping("/enrollments/{enrollmentId}")
    public Result<Void> drop(@PathVariable Long enrollmentId,
                             @RequestParam Long studentId) {
        enrollmentService.drop(enrollmentId, studentId);
        return Result.success();
    }

    @Operation(summary = "我的成绩册", description = "只含已完成且已录分的课程；学年为空表示全部学年")
    @GetMapping("/scores")
    public Result<StudentScoreSheetVO> scores(
            @RequestParam Long studentId,
            @RequestParam(required = false) String academicYear) {
        return Result.success(studentService.scoreSheet(new ScoreQuery(studentId, academicYear)));
    }
}
