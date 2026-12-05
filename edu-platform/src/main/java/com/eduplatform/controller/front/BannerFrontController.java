package com.eduplatform.controller.front;

import com.eduplatform.common.Result;
import com.eduplatform.service.BannerService;
import com.eduplatform.vo.BannerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台首页轮播浏览。
 */
@Tag(name = "前台-轮播", description = "首页启用中的轮播")
@RestController
@RequestMapping("/api/front/banners")
public class BannerFrontController {

    private final BannerService bannerService;

    public BannerFrontController(BannerService bannerService) {
        this.bannerService = bannerService;
    }

    @Operation(summary = "轮播列表", description = "服务端强制只返回启用项，按 sortOrder、id 排序")
    @GetMapping
    public Result<List<BannerVO>> list() {
        return Result.success(bannerService.listEnabled());
    }
}
