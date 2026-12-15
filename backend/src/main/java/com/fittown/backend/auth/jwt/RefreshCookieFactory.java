// 쿠키 속성 관리 

package com.fittown.backend.auth.jwt;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class RefreshCookieFactory {

    public static final String NAME = "refresh_token";

    private final boolean secure;

    public RefreshCookieFactory(@Value("${jwt.cookie-secure:false}") boolean secure) {
        this.secure = secure;
    }

    public ResponseCookie create(String value, Duration maxAge) {
        return base(value).maxAge(maxAge).build();
    }

    /** 로그아웃용: 같은 이름, 같은 경로의 쿠키를 즉시 만료시킨다. */
    public ResponseCookie expire() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)          // 자바스크립트에서 읽을 수 없음
                .secure(secure)
                .sameSite("Lax")         // 다른 사이트에서 보내는 POST 요청에는 붙지 않음
                .path("/api/auth");      // 이 경로의 요청에만 브라우저가 쿠키를 보냄
    }
}