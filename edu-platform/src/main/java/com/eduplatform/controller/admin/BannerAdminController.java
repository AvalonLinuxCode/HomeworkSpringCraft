package com.eduplatform.controller.admin;

import com.eduplatform.common.Result;
import com.eduplatform.dto.BannerDTO;
import com.eduplatform.service.BannerService;
import com.eduplatform.vo.BannerVO;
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
 * 后台轮播管理。
 */
@Tag(name = "后台-轮播", description = "首页轮播的维护")
@RestController
@RequestMapping("/api/admin/banners")
public class BannerAdminController {

    private final BannerService bannerService;

    public BannerAdminController(BannerService bannerService) {
        this.bannerService = bannerService;
    }

    @Operation(summary = "轮播列表", description = "全量（含停用），按 sortOrder、id 排序")
    @GetMapping
    public Result<List<BannerVO>> list() {
        return Result.success(bannerService.listAll());
    }

    @Operation(summary = "创建轮播", description = "linkUrl 只接受站内相对路径；返回主键")
    @PostMapping
    public Result<Long> create(@RequestBody BannerDTO dto) {
        return Result.success(bannerService.create(dto));
    }

    @Operation(summary = "更新轮播", description = "不存在返回 404")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody BannerDTO dto) {
        bannerService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除轮播", description = "不存在返回 404")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bannerService.delete(id);
        return Result.success();
    }
}
