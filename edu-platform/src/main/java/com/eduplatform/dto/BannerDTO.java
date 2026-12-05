package com.eduplatform.dto;

/**
 * 轮播新增/修改入参。linkUrl 只接受站内相对路径；空值按默认处理（sortOrder=0、enabled=true）。
 */
public record BannerDTO(String title, String subtitle, String linkUrl,
                        Integer sortOrder, Boolean enabled) {
}
