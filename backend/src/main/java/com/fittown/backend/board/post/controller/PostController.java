package com.fittown.backend.board.post.controller;

import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostCreateResponse;
import com.fittown.backend.board.post.service.PostService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.board.post.dto.PostDetailResponse;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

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

    /** 로그인하지 않아도 볼 수 있다. 토큰이 있으면 수정/삭제 가능 여부를 함께 계산한다 */
    @GetMapping("/{id}")
    public PostDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        Long userId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        boolean admin = jwt != null && "ADMIN".equals(jwt.getClaimAsString("role"));
        return postService.getDetail(id, userId, admin);
    }
}