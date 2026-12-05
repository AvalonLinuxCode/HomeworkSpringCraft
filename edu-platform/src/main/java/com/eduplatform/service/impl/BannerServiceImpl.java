package com.eduplatform.service.impl;

import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.BannerDTO;
import com.eduplatform.entity.Banner;
import com.eduplatform.mapper.BannerMapper;
import com.eduplatform.service.BannerService;
import com.eduplatform.vo.BannerVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BannerServiceImpl implements BannerService {

    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_SUBTITLE_LENGTH = 200;
    private static final int MAX_LINK_LENGTH = 255;

    private final BannerMapper bannerMapper;

    public BannerServiceImpl(BannerMapper bannerMapper) {
        this.bannerMapper = bannerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BannerVO> listAll() {
        return bannerMapper.selectAllOrdered().stream().map(BannerVO::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BannerVO> listEnabled() {
        return bannerMapper.selectEnabledOrdered().stream().map(BannerVO::from).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(BannerDTO dto) {
        Banner banner = new Banner();
        applyDto(banner, dto);
        bannerMapper.insert(banner);
        return banner.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BannerDTO dto) {
        Banner banner = requireBanner(id);
        applyDto(banner, dto);
        bannerMapper.updateById(banner);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireBanner(id);
        if (bannerMapper.deleteById(id) == 0) {
            throw new NotFoundException("轮播不存在");
        }
    }

    private Banner requireBanner(Long id) {
        Banner banner = id == null ? null : bannerMapper.selectById(id);
        if (banner == null) {
            throw new NotFoundException("轮播不存在");
        }
        return banner;
    }

    /** 校验并写回实体；null 入参按默认值归一（sortOrder=0、enabled=true）。 */
    private static void applyDto(Banner banner, BannerDTO dto) {
        if (dto == null) {
            throw new ValidationException("轮播信息不能为空");
        }
        banner.setTitle(requireTitle(dto.title()));
        banner.setSubtitle(optionalText(dto.subtitle(), MAX_SUBTITLE_LENGTH, "副标题"));
        banner.setLinkUrl(normalizeLink(dto.linkUrl()));
        banner.setSortOrder(dto.sortOrder() == null ? 0 : requireNonNegative(dto.sortOrder()));
        banner.setEnabled(dto.enabled() == null ? Boolean.TRUE : dto.enabled());
    }

    private static String requireTitle(String raw) {
        String title = raw == null ? null : raw.trim();
        if (title == null || title.isEmpty()) {
            throw new ValidationException("主标题不能为空");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("主标题不能超过 " + MAX_TITLE_LENGTH + " 字");
        }
        return title;
    }

    private static String optionalText(String raw, int maxLength, String label) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.length() > maxLength) {
            throw new ValidationException(label + "不能超过 " + maxLength + " 字");
        }
        return text;
    }

    /**
     * linkUrl 只允许站内相对路径：必须以 '/' 开头，且不得以 '//' 开头
     * （协议相对 URL 会跳到外域），从源头封死 javascript: 等伪协议注入。
     */
    private static String normalizeLink(String raw) {
        if (raw == null) {
            return null;
        }
        String link = raw.trim();
        if (link.isEmpty()) {
            return null;
        }
        if (link.length() > MAX_LINK_LENGTH) {
            throw new ValidationException("跳转链接不能超过 " + MAX_LINK_LENGTH + " 字");
        }
        if (!link.startsWith("/") || link.startsWith("//")) {
            throw new ValidationException("跳转链接必须是站内相对路径（如 /courses）");
        }
        return link;
    }

    private static Integer requireNonNegative(Integer value) {
        if (value < 0) {
            throw new ValidationException("排序值不能为负数");
        }
        return value;
    }
}
