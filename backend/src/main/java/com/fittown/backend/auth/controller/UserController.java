// 토큰의 sub(회원 id)를 꺼내서 서비스에 넘김 

package com.fittown.backend.auth.controller;

import com.fittown.backend.auth.dto.MeResponse;
import com.fittown.backend.auth.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@SecurityRequirement(name = "bearerAuth")   // Swagger 에서 이 API 에 토큰을 붙여 호출하게 한다
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getMe(Long.valueOf(jwt.getSubject()));
    }
}