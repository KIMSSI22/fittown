package com.fittown.backend.auth.controller;

import com.fittown.backend.auth.dto.LoginRequest;
import com.fittown.backend.auth.dto.LoginResponse;
import com.fittown.backend.auth.dto.LoginResult;
import com.fittown.backend.auth.dto.SignupRequest;
import com.fittown.backend.auth.dto.SignupResponse;
import com.fittown.backend.auth.dto.AvailabilityResponse;
import com.fittown.backend.auth.jwt.RefreshCookieFactory;
import com.fittown.backend.auth.service.AuthService;
import com.fittown.backend.auth.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.CookieValue;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieFactory cookieFactory;

    public AuthController(AuthService authService, RefreshTokenService refreshTokenService,
                          RefreshCookieFactory cookieFactory) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.cookieFactory = cookieFactory;
    }

    @PostMapping("/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    // 중복 확인 (로그인 없이 호출). 형식이 틀리면 400
    @GetMapping("/check-login-id")
    public AvailabilityResponse checkLoginId(@RequestParam String loginId) {
        return authService.checkLoginId(loginId);
    }

    @GetMapping("/check-nickname")
    public AvailabilityResponse checkNickname(@RequestParam String nickname) {
        return authService.checkNickname(nickname);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookieFactory.create(result.refreshToken(), refreshTokenService.lifetime()).toString())
                .body(result.body());
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = RefreshCookieFactory.NAME, required = false) String refreshToken) {
        LoginResult result = authService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        cookieFactory.create(result.refreshToken(), refreshTokenService.lifetime()).toString())
                .body(result.body());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookieFactory.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.expire().toString())
                .build();
    }
}