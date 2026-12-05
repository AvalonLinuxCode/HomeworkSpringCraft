package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.Banner;

import java.util.List;

/**
 * 轮播数据访问。排序查询见 BannerMapper.xml。
 */
public interface BannerMapper extends BaseMapper<Banner> {

    /** 后台列表：全量（含停用），sort_order、id 升序。 */
    List<Banner> selectAllOrdered();

    /** 前台列表：仅启用，sort_order、id 升序。 */
    List<Banner> selectEnabledOrdered();
}
