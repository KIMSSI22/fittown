package com.fittown.backend.auth.controller;

import com.fittown.backend.auth.dto.MeResponse;
import com.fittown.backend.auth.dto.UpdateMeRequest;
import com.fittown.backend.auth.dto.UpdateMeResult;
import com.fittown.backend.auth.jwt.RefreshCookieFactory;
import com.fittown.backend.auth.service.RefreshTokenService;
import com.fittown.backend.auth.service.UserService;
import com.fittown.backend.auth.dto.WithdrawRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

@RestController
@RequestMapping("/api/users")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieFactory cookieFactory;

    public UserController(UserService userService, RefreshTokenService refreshTokenService,
                          RefreshCookieFactory cookieFactory) {
        this.userService = userService;
        this.refreshTokenService = refreshTokenService;
        this.cookieFactory = cookieFactory;
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getMe(Long.valueOf(jwt.getSubject()));
    }

    @PutMapping("/me")
    public ResponseEntity<MeResponse> updateMe(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody UpdateMeRequest request) {
        UpdateMeResult result = userService.update(Long.valueOf(jwt.getSubject()), request);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (result.refreshToken() != null) {   // 비밀번호를 바꿨을 때만 새 Refresh 쿠키를 내려 준다
            response.header(HttpHeaders.SET_COOKIE,
                    cookieFactory.create(result.refreshToken(), refreshTokenService.lifetime()).toString());
        }
        return response.body(result.body());
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody WithdrawRequest request) {
        userService.withdraw(Long.valueOf(jwt.getSubject()), request);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieFactory.expire().toString())   // 브라우저의 Refresh 쿠키도 지운다
                .build();
    }
}