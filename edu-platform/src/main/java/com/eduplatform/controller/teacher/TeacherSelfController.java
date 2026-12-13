package com.eduplatform.controller.teacher;

import com.eduplatform.common.PageResult;
import com.eduplatform.common.Result;
import com.eduplatform.dto.TeacherCourseDTO;
import com.eduplatform.dto.TeachingCourseQuery;
import com.eduplatform.service.AdminClassService;
import com.eduplatform.service.GradeService;
import com.eduplatform.vo.AdminClassVO;
import com.eduplatform.vo.TeacherProfileVO;
import com.eduplatform.vo.TeachingCourseVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师个人中心与任课管理：个人信息、我的课程、开课、取消开课、班级下拉。
 *
 * <p><b>演示态说明</b>：后端不存在鉴权上下文，{@code instructorId} 由客户端显式携带，
 * 可被伪造；服务端仍做归属校验（非本人 403），只保证功能自洽，不属于安全设计。
 */
@Tag(name = "教师-个人与课程", description = "教师个人中心、我的课程、开课与取消开课、班级下拉")
@RestController
@RequestMapping("/api/teacher")
public class TeacherSelfController {

    private final GradeService gradeService;
    private final AdminClassService adminClassService;

    public TeacherSelfController(GradeService gradeService, AdminClassService adminClassService) {
        this.gradeService = gradeService;
        this.adminClassService = adminClassService;
    }

    @Operation(summary = "教师个人中心",
            description = "讲师不存在返回 404；userId 为空表示该教师暂无登录账号，改密不可用")
    @GetMapping("/profile")
    public Result<TeacherProfileVO> profile(@RequestParam Long instructorId) {
        return Result.success(gradeService.teacherProfile(instructorId));
    }

    @Operation(summary = "我的课程",
            description = "全状态（draft / published / archived），分页缺省 1/10，status 非法返回 400")
    @GetMapping("/courses")
    public Result<PageResult<TeachingCourseVO>> courses(TeachingCourseQuery query) {
        return Result.success(gradeService.teachingCourses(query));
    }

    @Operation(summary = "教师开课",
            description = "以本人名义开课并落库为 draft；credit / academicYear / term 必填")
    @PostMapping("/courses")
    public Result<Long> createCourse(@RequestBody TeacherCourseDTO dto) {
        return Result.success(gradeService.createTeachingCourse(dto));
    }

    @Operation(summary = "取消开课",
            description = "published → archived；非本人返回 403，状态不符返回 400，绝不做物理删除")
    @PostMapping("/courses/{courseId}/cancel")
    public Result<Void> cancelCourse(@PathVariable Long courseId, @RequestParam Long instructorId) {
        gradeService.cancelTeachingCourse(courseId, instructorId);
        return Result.success();
    }

    @Operation(summary = "班级下拉", description = "全部行政班级（含班主任姓名与学生数），供排名筛选使用")
    @GetMapping("/classes")
    public Result<List<AdminClassVO>> classes(@RequestParam Long instructorId) {
        return Result.success(adminClassService.list());
    }
}
