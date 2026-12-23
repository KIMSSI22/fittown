package com.fittown.backend.auth.dto;

import com.fittown.backend.auth.validation.AuthRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank
        @Size(min = 4, max = 20)
        @Pattern(regexp = AuthRules.LOGIN_ID_REGEXP, message = AuthRules.LOGIN_ID_MESSAGE)
        String loginId,

        // BCrypt 는 72바이트까지만 반영하고 한글은 글자당 3바이트라서, 영문/숫자/특수문자만 허용한다
        @NotBlank
        @Size(min = 8, max = 50)
        @Pattern(regexp = AuthRules.PASSWORD_REGEXP, message = AuthRules.PASSWORD_MESSAGE)
        String password,

        @NotBlank
        @Size(min = 2, max = 20)
        String nickname,

        @Email
        @Size(max = 255)
        String email    // 선택 입력
) {
    /** 앞뒤 공백을 뺀 닉네임으로 길이 검사, 중복 확인, 저장을 한다 */
    public SignupRequest {
        nickname = nickname == null ? null : nickname.strip();
    }
}