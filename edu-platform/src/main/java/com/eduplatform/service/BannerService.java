package com.eduplatform.service;

import com.eduplatform.dto.BannerDTO;
import com.eduplatform.vo.BannerVO;

import java.util.List;

/**
 * 首页轮播服务：后台维护 + 前台展示。
 */
public interface BannerService {

    /** 后台全量列表（含停用），按 sort_order、id 排序 */
    List<BannerVO> listAll();

    /** 前台列表（仅启用），按 sort_order、id 排序 */
    List<BannerVO> listEnabled();

    /** 创建轮播，返回主键 */
    Long create(BannerDTO dto);

    /** 更新轮播 */
    void update(Long id, BannerDTO dto);

    /** 删除轮播 */
    void delete(Long id);
}
