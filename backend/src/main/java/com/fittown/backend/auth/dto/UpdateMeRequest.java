package com.fittown.backend.auth.dto;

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
        @Pattern(regexp = "^[\\x21-\\x7E]+$", message = "비밀번호는 영문, 숫자, 특수문자만 사용할 수 있습니다")
        String newPassword
) {}