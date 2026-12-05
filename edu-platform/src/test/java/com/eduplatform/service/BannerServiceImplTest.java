package com.eduplatform.service.impl;

import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.BannerDTO;
import com.eduplatform.entity.Banner;
import com.eduplatform.mapper.BannerMapper;
import com.eduplatform.vo.BannerVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Ring A：轮播业务规则单元测试。不启动 Spring、不连数据库。
 */
@ExtendWith(MockitoExtension.class)
class BannerServiceImplTest {

    @Mock
    private BannerMapper bannerMapper;

    @InjectMocks
    private BannerServiceImpl bannerService;

    @Test
    void createNormalizesNullDefaults() {
        when(bannerMapper.insert(any(Banner.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Banner.class).setId(7L);
            return 1;
        });

        Long id = bannerService.create(new BannerDTO("标题", null, "", null, null));

        assertThat(id).isEqualTo(7L);
        ArgumentCaptor<Banner> captor = ArgumentCaptor.forClass(Banner.class);
        verify(bannerMapper).insert(captor.capture());
        Banner saved = captor.getValue();
        assertThat(saved.getSortOrder()).isZero();
        assertThat(saved.getEnabled()).isTrue();
        assertThat(saved.getSubtitle()).isNull();
        assertThat(saved.getLinkUrl()).isNull();
    }

    @Test
    void createTrimsTitle() {
        when(bannerMapper.insert(any(Banner.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Banner.class).setId(1L);
            return 1;
        });

        bannerService.create(new BannerDTO("  标题  ", "  副题 ", " /courses ", 10, false));

        ArgumentCaptor<Banner> captor = ArgumentCaptor.forClass(Banner.class);
        verify(bannerMapper).insert(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("标题");
        assertThat(captor.getValue().getSubtitle()).isEqualTo("副题");
        assertThat(captor.getValue().getLinkUrl()).isEqualTo("/courses");
        assertThat(captor.getValue().getEnabled()).isFalse();
    }

    @Test
    void createRejectsBlankTitle() {
        assertThatThrownBy(() -> bannerService.create(new BannerDTO("   ", null, null, 0, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("主标题");
        verify(bannerMapper, never()).insert(any(Banner.class));
    }

    @Test
    void createRejectsOverlongTitle() {
        String longTitle = "字".repeat(101);
        assertThatThrownBy(() -> bannerService.create(new BannerDTO(longTitle, null, null, 0, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("100");
    }

    @Test
    void createRejectsNegativeSortOrder() {
        assertThatThrownBy(() -> bannerService.create(new BannerDTO("标题", null, null, -1, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("负数");
    }

    @Test
    void createRejectsAbsoluteLinkUrl() {
        assertThatThrownBy(() -> bannerService.create(new BannerDTO("标题", null, "http://evil.com", 0, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("站内相对路径");
    }

    @Test
    void createRejectsProtocolRelativeLinkUrl() {
        assertThatThrownBy(() -> bannerService.create(new BannerDTO("标题", null, "//cdn.example.com/x.png", 0, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("站内相对路径");
    }

    @Test
    void createRejectsJavascriptLinkUrl() {
        assertThatThrownBy(() -> bannerService.create(new BannerDTO("标题", null, "javascript:alert(1)", 0, true)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("站内相对路径");
    }

    @Test
    void createRejectsNullDto() {
        assertThatThrownBy(() -> bannerService.create(null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void updateNonexistentThrowsNotFound() {
        when(bannerMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> bannerService.update(99L, new BannerDTO("标题", null, null, 0, true)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("轮播不存在");
        verify(bannerMapper, never()).updateById(any(Banner.class));
    }

    @Test
    void updateWritesBackAllFields() {
        Banner existing = new Banner();
        existing.setId(1L);
        existing.setTitle("旧标题");
        existing.setSubtitle("旧副题");
        existing.setLinkUrl("/old");
        when(bannerMapper.selectById(1L)).thenReturn(existing);

        bannerService.update(1L, new BannerDTO("新标题", null, "/new", 5, false));

        ArgumentCaptor<Banner> captor = ArgumentCaptor.forClass(Banner.class);
        verify(bannerMapper).updateById(captor.capture());
        Banner saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("新标题");
        assertThat(saved.getSubtitle()).isNull();
        assertThat(saved.getLinkUrl()).isEqualTo("/new");
        assertThat(saved.getSortOrder()).isEqualTo(5);
        assertThat(saved.getEnabled()).isFalse();
    }

    @Test
    void deleteNonexistentThrowsNotFound() {
        when(bannerMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> bannerService.delete(99L))
                .isInstanceOf(NotFoundException.class);
        verify(bannerMapper, never()).deleteById(99L);
    }

    @Test
    void deleteRacesWithMissingRowThrowsNotFound() {
        when(bannerMapper.selectById(1L)).thenReturn(new Banner());
        when(bannerMapper.deleteById(1L)).thenReturn(0);

        assertThatThrownBy(() -> bannerService.delete(1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void listAllMapsInMapperOrder() {
        Banner b1 = banner(1L, "A", true);
        Banner b2 = banner(2L, "B", false);
        when(bannerMapper.selectAllOrdered()).thenReturn(List.of(b1, b2));

        List<BannerVO> result = bannerService.listAll();

        assertThat(result).extracting(BannerVO::title).containsExactly("A", "B");
        assertThat(result).extracting(BannerVO::enabled).containsExactly(true, false);
    }

    @Test
    void listEnabledPassesThroughOnlyEnabledRows() {
        when(bannerMapper.selectEnabledOrdered()).thenReturn(List.of(banner(2L, "B", true)));

        List<BannerVO> result = bannerService.listEnabled();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("B");
        verify(bannerMapper).selectEnabledOrdered();
    }

    private static Banner banner(Long id, String title, Boolean enabled) {
        Banner banner = new Banner();
        banner.setId(id);
        banner.setTitle(title);
        banner.setSortOrder(10);
        banner.setEnabled(enabled);
        return banner;
    }
}
