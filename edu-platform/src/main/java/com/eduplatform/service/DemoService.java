package com.eduplatform.service;

import com.eduplatform.vo.DemoAccountVO;

import java.util.List;

/**
 * 演示态支撑：登录页三身份候选账号与学年下拉。
 */
public interface DemoService {

    /**
     * 按角色列出候选账号。
     *
     * @param role admin / teacher / student，其他值抛 {@code ValidationException}
     */
    List<DemoAccountVO> accounts(String role);

    /** 学年下拉：选课表 ∪ 课程表的非空学年，倒序（字典序即时间序）。 */
    List<String> academicYears();
}