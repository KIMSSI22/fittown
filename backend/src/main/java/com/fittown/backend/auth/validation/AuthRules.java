package com.fittown.backend.auth.validation;

import java.util.regex.Pattern;

/**
 * 가입, 회원정보 수정에서 같이 쓰는 입력 규칙. (프론트 utils/authRules.js 와 맞춘다)
 * 어노테이션에 넣을 수 있게 문자열 상수로 둔다.
 */
public final class AuthRules {

    private AuthRules() {
    }

    public static final String LOGIN_ID_REGEXP = "^[a-zA-Z0-9_]{4,20}$";
    public static final String LOGIN_ID_MESSAGE = "아이디는 영문, 숫자, _ 로 4~20자여야 합니다";

    // 영문, 숫자, 특수문자를 각각 1자 이상 포함하고, 이 세 종류만 쓸 수 있다 (한글, 공백 불가).
    // BCrypt 는 72바이트까지만 반영해서 한글(글자당 3바이트)을 막고, 길이는 @Size 로 8~50자를 따로 검사한다.
    public static final String PASSWORD_REGEXP =
            "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9])[\\x21-\\x7E]+$";
    public static final String PASSWORD_MESSAGE = "비밀번호는 영문, 숫자, 특수문자를 모두 포함해야 합니다 (한글, 공백 불가)";

    public static final int NICKNAME_MIN = 2;
    public static final int NICKNAME_MAX = 20;

    private static final Pattern LOGIN_ID = Pattern.compile(LOGIN_ID_REGEXP);

    public static boolean isValidLoginId(String loginId) {
        return loginId != null && LOGIN_ID.matcher(loginId).matches();
    }

    /** 앞뒤 공백을 뺀 길이로 본다 */
    public static boolean isValidNickname(String nickname) {
        if (nickname == null) {
            return false;
        }
        int length = nickname.strip().length();
        return length >= NICKNAME_MIN && length <= NICKNAME_MAX;
    }
}