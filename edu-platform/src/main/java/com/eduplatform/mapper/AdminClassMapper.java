package com.eduplatform.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eduplatform.entity.AdminClass;
import com.eduplatform.vo.AdminClassVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 行政班级数据访问。联表/聚合查询见 {@code AdminClassMapper.xml}。
 */
public interface AdminClassMapper extends BaseMapper<AdminClass> {

    /** 班级列表（含班主任姓名与学生数），按 id 升序。 */
    List<AdminClassVO> selectAllWithCount();

    /** 单个班级出参（含班主任姓名与学生数）。 */
    AdminClassVO selectVoById(@Param("id") Long id);

    /** 班级重名检查；excludeId 排除自身（更新场景），新建时传 null。 */
    long countByName(@Param("name") String name, @Param("excludeId") Long excludeId);
}