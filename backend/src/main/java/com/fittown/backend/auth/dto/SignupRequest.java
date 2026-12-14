package com.fittown.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank
        @Size(min = 4, max = 20)
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "아이디는 영문, 숫자, _ 만 사용할 수 있습니다")
        String loginId,

        // BCrypt 는 72바이트까지만 반영하고 한글은 글자당 3바이트라서, 영문/숫자/특수문자만 허용한다
        @NotBlank
        @Size(min = 8, max = 50)
        @Pattern(regexp = "^[\\x21-\\x7E]+$", message = "비밀번호는 영문, 숫자, 특수문자만 사용할 수 있습니다")
        String password,

        @NotBlank
        @Size(min = 2, max = 20)
        String nickname,

        @Email
        @Size(max = 255)
        String email    // 선택 입력
) {}