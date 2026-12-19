package com.fittown.backend.board.post.controller;

import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostCreateResponse;
import com.fittown.backend.board.post.dto.PostDetailResponse;
import com.fittown.backend.board.post.dto.PostListResponse;
import com.fittown.backend.board.post.service.PostListService;
import com.fittown.backend.board.post.service.PostService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@Tag(name = "게시글")
@SecurityRequirement(name = "bearerAuth")
public class PostController {

    private final PostService postService;
    private final PostListService postListService;

    public PostController(PostService postService, PostListService postListService) {
        this.postService = postService;
        this.postListService = postListService;
    }

    /** 목록. 로그인하지 않아도 볼 수 있다. page는 1부터 */
    @GetMapping
    public PostListResponse list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String sidoCode,
            @RequestParam(required = false) String sigunguCode,
            @RequestParam(required = false) String admCode,
            @RequestParam(required = false) String searchType,
            @RequestParam(required = false) String keyword) {
        return postListService.list(page, size, category, sidoCode, sigunguCode, admCode, searchType, keyword);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostCreateResponse create(@AuthenticationPrincipal Jwt jwt,
                                     @RequestBody PostCreateRequest request) {
        requireLogin(jwt);
        return new PostCreateResponse(postService.create(userId(jwt), isAdmin(jwt), request));
    }

    /**
     * 로그인하지 않아도 볼 수 있다. 토큰이 있으면 수정/삭제 가능 여부를 함께 계산한다.
     * countView=false면 조회수를 올리지 않는다(수정 화면용).
     */
    @GetMapping("/{id}")
    public PostDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                                     @RequestParam(defaultValue = "true") boolean countView) {
        Long userId = jwt == null ? null : userId(jwt);
        return postService.getDetail(id, userId, isAdmin(jwt), countView);
    }

    /** 수정. 요청 본문은 작성과 같다 */
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                       @RequestBody PostCreateRequest request) {
        requireLogin(jwt);
        postService.update(id, userId(jwt), isAdmin(jwt), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        requireLogin(jwt);
        postService.delete(id, userId(jwt), isAdmin(jwt));
    }

    private static void requireLogin(Jwt jwt) {
        if (jwt == null) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private static boolean isAdmin(Jwt jwt) {
        return jwt != null && "ADMIN".equals(jwt.getClaimAsString("role"));
    }
}