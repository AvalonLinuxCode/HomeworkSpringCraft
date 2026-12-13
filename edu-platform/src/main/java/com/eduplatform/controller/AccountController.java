package com.eduplatform.controller;

import com.eduplatform.common.Result;
import com.eduplatform.dto.ChangePasswordDTO;
import com.eduplatform.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号操作（管理员 / 教师 / 学员共用一份实现）。
 *
 * <p>演示态无鉴权：客户端显式携带 {@code userId}，后端不存在「当前登录用户」抽象；
 * 本端点只负责真实的口令校验与 BCrypt 摘要写库。
 */
@Tag(name = "账号", description = "三身份共用的账号操作（演示态无鉴权）")
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Operation(summary = "修改登录密码",
            description = "校验原密码后写入 BCrypt 摘要；userId 为空 / 弱口令 / 新旧相同返回 400，用户不存在返回 404")
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody ChangePasswordDTO dto) {
        accountService.changePassword(dto);
        return Result.success();
    }
}
