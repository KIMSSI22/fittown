package com.fittown.backend.auth.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuthRulesTest {

    @ParameterizedTest
    @ValueSource(strings = {"abcd123!", "Passw0rd#", "a1!aaaaa", "x_9~yyyy"})
    void 영문_숫자_특수문자가_모두_있으면_통과(String password) {
        assertTrue(password.matches(AuthRules.PASSWORD_REGEXP));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abcdefgh",    // 영문만
            "12345678",    // 숫자만
            "abcd1234",    // 특수문자 없음
            "abcd!@#$",    // 숫자 없음
            "1234!@#$",    // 영문 없음
            "abc 123!",    // 공백
            "비밀번호1!a"   // 한글
    })
    void 하나라도_빠지거나_허용하지_않는_문자가_있으면_실패(String password) {
        assertFalse(password.matches(AuthRules.PASSWORD_REGEXP));
    }

    @Test
    void 아이디_형식() {
        assertTrue(AuthRules.isValidLoginId("user_01"));
        assertFalse(AuthRules.isValidLoginId("abc"));          // 4자 미만
        assertFalse(AuthRules.isValidLoginId("user-01"));      // - 불가
        assertFalse(AuthRules.isValidLoginId(null));
    }

    @Test
    void 닉네임은_앞뒤_공백을_빼고_2자_이상_20자_이하() {
        assertTrue(AuthRules.isValidNickname("길동"));
        assertFalse(AuthRules.isValidNickname(" 길 "));
        assertFalse(AuthRules.isValidNickname("a".repeat(21)));
        assertFalse(AuthRules.isValidNickname(null));
    }
}