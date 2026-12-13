package com.eduplatform.service.impl;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.ChangePasswordDTO;
import com.eduplatform.entity.User;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.AccountService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 账号服务实现：演示态唯一真实写库的账号操作是修改密码。
 *
 * <p>口令只以 BCrypt 摘要形式落库；任何日志与响应都不得回显明文或摘要。
 */
@Service
public class AccountServiceImpl implements AccountService {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MAX_PASSWORD_LENGTH = 32;

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    public AccountServiceImpl(UserMapper userMapper, BCryptPasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO dto) {
        if (dto.userId() == null) {
            throw new ValidationException("用户 ID 不能为空");
        }

        String newPassword = dto.newPassword();
        // 纯入参校验放在查库之前：弱口令/空口令不应产生任何数据库或摘要器调用。
        if (newPassword == null
                || newPassword.length() < MIN_PASSWORD_LENGTH
                || newPassword.length() > MAX_PASSWORD_LENGTH) {
            throw new ValidationException("新密码长度应为 6~32 位");
        }

        User user = userMapper.selectById(dto.userId());
        if (user == null) {
            throw new NotFoundException("用户不存在");
        }

        if (newPassword.equals(dto.oldPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }

        if (dto.oldPassword() == null
                || !passwordEncoder.matches(dto.oldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }

        String encoded = passwordEncoder.encode(newPassword);
        int updated = userMapper.updatePassword(dto.userId(), encoded);
        if (updated == 0) {
            // 查库与更新之间账号被删除的竞态：按不存在处理，不回显任何账号细节。
            throw new NotFoundException("用户不存在");
        }
    }
}
