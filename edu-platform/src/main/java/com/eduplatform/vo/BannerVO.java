package com.eduplatform.vo;

import com.eduplatform.entity.Banner;

/**
 * 轮播出参。linkUrl 为 null 表示该条纯展示、不可点击。
 */
public record BannerVO(Long id, String title, String subtitle, String linkUrl,
                       Integer sortOrder, Boolean enabled) {

    public static BannerVO from(Banner entity) {
        return new BannerVO(entity.getId(), entity.getTitle(), entity.getSubtitle(),
                entity.getLinkUrl(), entity.getSortOrder(), entity.getEnabled());
    }
}
