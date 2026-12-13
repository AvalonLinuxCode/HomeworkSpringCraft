package com.eduplatform.controller.admin;

import com.eduplatform.common.Result;
import com.eduplatform.dto.AdminClassDTO;
import com.eduplatform.service.AdminClassService;
import com.eduplatform.vo.AdminClassVO;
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

import java.util.List;

/**
 * 后台行政班级维护（管理员域），同时为教师端提供班级下拉数据源。
 */
@Tag(name = "后台-行政班级", description = "行政班级维护")
@RestController
@RequestMapping("/api/admin/classes")
public class AdminClassAdminController {

    private final AdminClassService adminClassService;

    public AdminClassAdminController(AdminClassService adminClassService) {
        this.adminClassService = adminClassService;
    }

    @Operation(summary = "班级列表", description = "含班主任姓名与学生数，按 id 升序")
    @GetMapping
    public Result<List<AdminClassVO>> list() {
        return Result.success(adminClassService.list());
    }

    @Operation(summary = "班级详情", description = "不存在返回 404")
    @GetMapping("/{id}")
    public Result<AdminClassVO> get(@PathVariable Long id) {
        return Result.success(adminClassService.getById(id));
    }

    @Operation(summary = "新建班级", description = "名称唯一；班主任不存在返回 404")
    @PostMapping
    public Result<Long> create(@RequestBody AdminClassDTO dto) {
        return Result.success(adminClassService.create(dto));
    }

    @Operation(summary = "更新班级", description = "名称唯一性排除自身；可空字段允许清空")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody AdminClassDTO dto) {
        adminClassService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除班级", description = "班下仍有学生时返回 400")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminClassService.delete(id);
        return Result.success();
    }
}
