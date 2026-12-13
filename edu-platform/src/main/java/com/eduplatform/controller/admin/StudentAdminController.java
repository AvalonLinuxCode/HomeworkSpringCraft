package com.eduplatform.controller.admin;

import com.eduplatform.common.PageResult;
import com.eduplatform.common.Result;
import com.eduplatform.dto.StudentDTO;
import com.eduplatform.dto.StudentQuery;
import com.eduplatform.service.StudentService;
import com.eduplatform.vo.StudentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台学生名单维护（管理员域）。
 *
 * <p>演示态无鉴权；新增/更新时可选地同步学生登录账号（role=student）。
 */
@Tag(name = "后台-学生", description = "学生学籍维护")
@RestController
@RequestMapping("/api/admin/students")
public class StudentAdminController {

    private final StudentService studentService;

    public StudentAdminController(StudentService studentService) {
        this.studentService = studentService;
    }

    @Operation(summary = "学生列表", description = "分页 + 关键字（姓名/学号/用户名）/班级/入学年份筛选；分页参数缺省为 1/10")
    @GetMapping
    public Result<PageResult<StudentVO>> list(StudentQuery query) {
        return Result.success(studentService.list(query));
    }

    @Operation(summary = "学生详情", description = "不存在返回 404")
    @GetMapping("/{id}")
    public Result<StudentVO> get(@PathVariable Long id) {
        return Result.success(studentService.getById(id));
    }

    @Operation(summary = "新增学生", description = "同事务创建学生账号（可选）；学号/用户名/邮箱判重，班级不存在返回 404")
    @PostMapping
    public Result<Long> create(@RequestBody StudentDTO dto) {
        return Result.success(studentService.create(dto));
    }

    @Operation(summary = "更新学生", description = "可空字段允许清空；学号唯一性排除自身")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody StudentDTO dto) {
        studentService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除学生", description = "存在选课或成绩记录时返回 400")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return Result.success();
    }
}
