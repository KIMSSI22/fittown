package com.fittown.backend.board.post.controller;

import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostCreateResponse;
import com.fittown.backend.board.post.service.PostService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@Tag(name = "게시글")
@SecurityRequirement(name = "bearerAuth")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostCreateResponse create(@AuthenticationPrincipal Jwt jwt,
                                     @RequestBody PostCreateRequest request) {
        if (jwt == null) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        long userId = Long.parseLong(jwt.getSubject());
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("role"));
        return new PostCreateResponse(postService.create(userId, admin, request));
    }
}