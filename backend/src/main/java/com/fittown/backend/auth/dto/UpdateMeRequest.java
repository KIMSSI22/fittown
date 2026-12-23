package com.fittown.backend.auth.dto;

import com.fittown.backend.auth.validation.AuthRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateMeRequest(
        @NotBlank String currentPassword,

        @NotBlank
        @Size(min = 2, max = 20)
        String nickname,

        @Email
        @Size(max = 255)
        String email,

        // 비밀번호를 바꿀 때만 보낸다. 가입 때와 같은 규칙 (null 이면 검사하지 않는다)
        @Size(min = 8, max = 50)
        @Pattern(regexp = AuthRules.PASSWORD_REGEXP, message = AuthRules.PASSWORD_MESSAGE)
        String newPassword
) {
    /** 앞뒤 공백을 뺀 닉네임으로 길이 검사, 중복 확인, 저장을 한다 */
    public UpdateMeRequest {
        nickname = nickname == null ? null : nickname.strip();
    }
}