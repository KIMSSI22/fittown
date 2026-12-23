package com.fittown.backend.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class NicknameStripTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void 가입할_때_닉네임_앞뒤_공백을_뺀다() {
        assertThat(signup(" 둔산 주민 ").nickname()).isEqualTo("둔산 주민");
    }

    @Test
    void 수정할_때_닉네임_앞뒤_공백을_뺀다() {
        assertThat(new UpdateMeRequest("pw", " 둔산주민 ", null, null).nickname()).isEqualTo("둔산주민");
    }

    @Test
    void 공백을_빼고_한_글자면_검사에_걸린다() {
        assertThat(validator.validate(signup("a "))).isNotEmpty();
        assertThat(validator.validate(signup("ab "))).isEmpty();
    }

    private static SignupRequest signup(String nickname) {
        return new SignupRequest("fittown01", "example-Pw1!", nickname, null);
    }
}