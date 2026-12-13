package com.eduplatform.service;

import com.eduplatform.dto.AdminClassDTO;
import com.eduplatform.vo.AdminClassVO;

import java.util.List;

/**
 * 行政班级服务：管理员 CRUD；教师端班级下拉也委托 {@link #list()}。
 */
public interface AdminClassService {

    /** 全部班级（含班主任姓名与学生数），按 id 升序。 */
    List<AdminClassVO> list();

    /** 班级详情。 */
    AdminClassVO getById(Long id);

    /** 新建班级（名称唯一）。 */
    Long create(AdminClassDTO dto);

    /** 更新班级（名称唯一，排除自身）。 */
    void update(Long id, AdminClassDTO dto);

    /** 删除班级：班下仍有学生时拒绝。 */
    void delete(Long id);
}