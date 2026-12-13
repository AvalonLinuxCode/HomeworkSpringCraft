package com.eduplatform.service;

import com.eduplatform.common.BusinessException;
import com.eduplatform.common.NotFoundException;
import com.eduplatform.common.ValidationException;
import com.eduplatform.dto.ChangePasswordDTO;
import com.eduplatform.entity.User;
import com.eduplatform.mapper.UserMapper;
import com.eduplatform.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ring A：修改登录密码的业务规则。不启动 Spring、不连数据库。
 *
 * <p>摘要器用 mock，才能验证「用户不存在时根本不碰摘要器」；成功用例的期望摘要
 * 由真实 {@link BCryptPasswordEncoder} 生成，保证前缀/长度/不含明文三项断言有意义。
 */
@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    private static final String OLD_PASSWORD = "OldPass123";
    private static final String NEW_PASSWORD = "NewPass123";
    private static final String OLD_HASH = new BCryptPasswordEncoder().encode(OLD_PASSWORD);
    private static final String NEW_HASH = new BCryptPasswordEncoder().encode(NEW_PASSWORD);

    @Mock
    private UserMapper userMapper;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private AccountServiceImpl accountService;

    @Test
    void changePasswordWritesBcryptHashWithoutPlaintext() {
        when(userMapper.selectById(1L)).thenReturn(userWithPassword(OLD_HASH));
        when(passwordEncoder.matches(OLD_PASSWORD, OLD_HASH)).thenReturn(true);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_HASH);
        when(userMapper.updatePassword(eq(1L), anyString())).thenReturn(1);

        accountService.changePassword(new ChangePasswordDTO(1L, OLD_PASSWORD, NEW_PASSWORD));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).updatePassword(eq(1L), captor.capture());
        assertThat(captor.getValue())
                .isEqualTo(NEW_HASH)
                .startsWith("$2a$")
                .hasSize(60)
                .doesNotContain(NEW_PASSWORD);
    }

    @Test
    void wrongOldPasswordIsRejectedWithoutUpdate() {
        when(userMapper.selectById(1L)).thenReturn(userWithPassword(OLD_HASH));
        when(passwordEncoder.matches("WrongPass123", OLD_HASH)).thenReturn(false);

        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordDTO(1L, "WrongPass123", NEW_PASSWORD)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("原密码不正确");

        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void missingUserThrowsNotFoundWithoutTouchingPasswordEncoder() {
        when(userMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordDTO(99L, OLD_PASSWORD, NEW_PASSWORD)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("用户不存在");

        verifyNoInteractions(passwordEncoder);
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void weakPasswordIsRejectedBeforeLoadingUser() {
        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordDTO(1L, OLD_PASSWORD, "12345")))
                .isInstanceOf(ValidationException.class)
                .hasMessage("新密码长度应为 6~32 位");

        verifyNoInteractions(userMapper);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void newPasswordSameAsOldIsRejected() {
        when(userMapper.selectById(1L)).thenReturn(userWithPassword(OLD_HASH));

        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordDTO(1L, OLD_PASSWORD, OLD_PASSWORD)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("新密码不能与原密码相同");

        verifyNoInteractions(passwordEncoder);
        verify(userMapper, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void nullUserIdIsRejectedBeforeAnyLookup() {
        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordDTO(null, OLD_PASSWORD, NEW_PASSWORD)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("用户 ID 不能为空");

        verifyNoInteractions(userMapper);
        verifyNoInteractions(passwordEncoder);
    }

    private static User userWithPassword(String password) {
        User user = new User();
        user.setId(1L);
        user.setPassword(password);
        return user;
    }
}
