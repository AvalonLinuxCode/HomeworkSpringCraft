package com.eduplatform.mapper;

import com.eduplatform.dto.BannerDTO;
import com.eduplatform.entity.Banner;
import com.eduplatform.service.BannerService;
import com.eduplatform.vo.BannerVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.eduplatform.common.NotFoundException;

/**
 * Ring B：轮播持久层集成测试，连真实 PostgreSQL 18（独立库 edu_platform_test，每个用例重放 schema.sql）。
 *
 * <p>注意：schema.sql 重放后自带 3 条种子轮播，涉及全局计数的断言需按名称定位。
 */
class BannerMapperIT extends AbstractMapperIT {

    @Autowired
    private BannerMapper bannerMapper;

    @Autowired
    private BannerService bannerService;

    @Test
    void seedBannersExistAndOrdered() {
        List<Banner> all = bannerMapper.selectAllOrdered();

        assertThat(all).hasSizeGreaterThanOrEqualTo(3);
        assertThat(all).extracting(Banner::getTitle)
                .startsWith("在线教育平台", "课程浏览", "后台管理");
        assertThat(all).allSatisfy(banner -> assertThat(banner.getEnabled()).isTrue());
    }

    @Test
    void createRoundtripReturnsId() {
        Long id = bannerService.create(new BannerDTO("IT轮播", "副标题", "/courses/1", 5, true));

        Banner saved = bannerMapper.selectById(id);
        assertThat(saved).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("IT轮播");
        assertThat(saved.getSubtitle()).isEqualTo("副标题");
        assertThat(saved.getLinkUrl()).isEqualTo("/courses/1");
        assertThat(saved.getSortOrder()).isEqualTo(5);
        assertThat(saved.getEnabled()).isTrue();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void updateClearsNullableColumnsViaAlwaysStrategy() {
        Long id = bannerService.create(new BannerDTO("待改", "旧副题", "/old", 10, true));

        bannerService.update(id, new BannerDTO("已改", null, null, 20, false));

        Banner saved = bannerMapper.selectById(id);
        assertThat(saved.getTitle()).isEqualTo("已改");
        // FieldStrategy.ALWAYS：null 也要写库，否则清空不生效
        assertThat(saved.getSubtitle()).isNull();
        assertThat(saved.getLinkUrl()).isNull();
        assertThat(saved.getEnabled()).isFalse();
    }

    @Test
    void frontQueryExcludesDisabledAndKeepsSortOrder() {
        bannerService.create(new BannerDTO("停用项", null, null, 1, false));
        bannerService.create(new BannerDTO("启用插队项", null, null, 2, true));

        List<BannerVO> enabled = bannerService.listEnabled();

        assertThat(enabled).extracting(BannerVO::title)
                .doesNotContain("停用项")
                .startsWith("启用插队项", "在线教育平台");
        assertThat(enabled).allSatisfy(vo -> assertThat(vo.enabled()).isTrue());
    }

    @Test
    void deleteRemovesRowAndMissingIdThrows() {
        Long id = bannerService.create(new BannerDTO("待删", null, null, 9, true));

        bannerService.delete(id);
        assertThat(bannerMapper.selectById(id)).isNull();

        assertThatThrownBy(() -> bannerService.delete(id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteByIdReturnsZeroForMissingRow() {
        // MyBatis-Plus 契约：删不到行返回 0，而不是抛异常（Service 层据此判存在性）
        assertThat(bannerMapper.deleteById(999999L)).isZero();
    }

    @Test
    void updateBumpsUpdatedAt() throws InterruptedException {
        Long id = bannerService.create(new BannerDTO("时间戳", null, null, 1, true));
        Banner before = bannerMapper.selectById(id);

        Thread.sleep(10);
        bannerService.update(id, new BannerDTO("时间戳2", null, null, 1, true));

        Banner after = bannerMapper.selectById(id);
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }
}
