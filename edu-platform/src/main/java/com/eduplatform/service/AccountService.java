package com.eduplatform.service;

import com.eduplatform.dto.ChangePasswordDTO;

/**
 * 账号服务（管理员 / 教师 / 学员共用一份实现）：演示态唯一真实写库的账号操作是改密。
 */
public interface AccountService {

    /**
     * 修改登录密码：校验原密码（BCrypt matches）后写入新摘要。
     *
     * <p>任何日志与响应都不得回显口令或摘要。
     */
    void changePassword(ChangePasswordDTO dto);
}