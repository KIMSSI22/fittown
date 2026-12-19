package com.fittown.backend.board.comment.controller;

import com.fittown.backend.board.comment.dto.CommentPageResponse;
import com.fittown.backend.board.comment.service.CommentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "댓글")
@SecurityRequirement(name = "bearerAuth")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** 목록. 로그인하지 않아도 볼 수 있다. 토큰이 있으면 수정/삭제 가능 여부를 함께 계산한다 */
    @GetMapping("/posts/{postId}/comments")
    public CommentPageResponse list(@AuthenticationPrincipal Jwt jwt,
                                    @PathVariable long postId,
                                    @RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        Long userId = jwt == null ? null : userId(jwt);
        return commentService.list(postId, page, size, userId, isAdmin(jwt));
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private static boolean isAdmin(Jwt jwt) {
        return jwt != null && "ADMIN".equals(jwt.getClaimAsString("role"));
    }
}