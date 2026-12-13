package com.eduplatform.controller;

import com.eduplatform.common.Result;
import com.eduplatform.service.DemoService;
import com.eduplatform.vo.DemoAccountVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 演示态支撑端点：登录页三身份候选账号与学年下拉。
 *
 * <p>演示态无鉴权，这些端点只读且不返回任何口令信息。
 */
@Tag(name = "演示支撑", description = "登录页身份候选与学年下拉")
@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final DemoService demoService;

    public DemoController(DemoService demoService) {
        this.demoService = demoService;
    }

    @Operation(summary = "候选账号",
            description = "role ∈ {admin, teacher, student}；非法身份返回 400「身份只能是 admin / teacher / student」")
    @GetMapping("/accounts")
    public Result<List<DemoAccountVO>> accounts(@RequestParam String role) {
        return Result.success(demoService.accounts(role));
    }

    @Operation(summary = "学年下拉",
            description = "选课表与课程表非空学年的并集，按学年倒序（字典序即时间序）")
    @GetMapping("/academic-years")
    public Result<List<String>> academicYears() {
        return Result.success(demoService.academicYears());
    }
}
