package com.fittown.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.auth.jwt.JwtTokenProvider;
import com.fittown.backend.auth.repository.UserRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceCheckTest {

    private UserRepository userRepository;
    private AuthService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        service = new AuthService(userRepository, mock(PasswordEncoder.class), mock(JwtTokenProvider.class),
                mock(RefreshTokenService.class));
    }

    @Test
    void 없는_아이디는_사용_가능() {
        when(userRepository.existsByLoginId("newuser")).thenReturn(false);

        assertTrue(service.checkLoginId("newuser").available());
    }

    @Test
    void 있는_아이디는_사용_불가() {
        when(userRepository.existsByLoginId("tester")).thenReturn(true);

        assertFalse(service.checkLoginId("tester").available());
    }

    @Test
    void 형식이_틀린_아이디는_조회하지_않고_400() {
        BusinessException e = assertThrows(BusinessException.class, () -> service.checkLoginId("ab"));

        assertEquals(ErrorCode.INVALID_INPUT, e.getErrorCode());
        verify(userRepository, never()).existsByLoginId(anyString());
    }

    @Test
    void 닉네임은_앞뒤_공백을_빼고_확인한다() {
        when(userRepository.existsByNicknameAndDeletedAtIsNull("길동")).thenReturn(true);

        assertFalse(service.checkNickname("  길동 ").available());
    }

    @Test
    void 없는_닉네임은_사용_가능() {
        when(userRepository.existsByNicknameAndDeletedAtIsNull("새닉네임")).thenReturn(false);

        assertTrue(service.checkNickname("새닉네임").available());
    }

    @Test
    void 길이가_틀린_닉네임은_조회하지_않고_400() {
        BusinessException e = assertThrows(BusinessException.class, () -> service.checkNickname(" a "));

        assertEquals(ErrorCode.INVALID_INPUT, e.getErrorCode());
        verify(userRepository, never()).existsByNicknameAndDeletedAtIsNull(anyString());
    }
}