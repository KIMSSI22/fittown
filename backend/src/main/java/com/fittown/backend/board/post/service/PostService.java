package com.fittown.backend.board.post.service;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.board.post.dto.PostDetailResponse;
import com.fittown.backend.board.post.dto.PostDetailRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    static final int MAX_TITLE_LENGTH = 100;
    /** 에디터 HTML 원문의 상한. 글자 수 제한(3,000자)과 별개로 비정상적으로 큰 요청을 막는다 */
    static final int MAX_RAW_CONTENT_LENGTH = 30_000;

    private final PostRepository postRepository;
    private final PostRegionResolver regionResolver;
    private final PostContentSanitizer sanitizer;

    public PostService(PostRepository postRepository, PostRegionResolver regionResolver,
                       PostContentSanitizer sanitizer) {
        this.postRepository = postRepository;
        this.regionResolver = regionResolver;
        this.sanitizer = sanitizer;
    }

    /** 게시글을 작성하고 새 글의 id를 돌려준다. 공지는 관리자만 가능 */
    public long create(long userId, boolean admin, PostCreateRequest request) {
        PostCategory category = PostCategory.fromCode(request.category());
        if (category == null) {
            throw invalid("말머리를 선택해 주세요");
        }

        String title = request.title() == null ? "" : request.title().strip();
        if (title.isEmpty()) {
            throw invalid("제목을 입력해 주세요");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw invalid("제목은 " + MAX_TITLE_LENGTH + "자까지 쓸 수 있어요");
        }

        String content = request.content();
        if (content == null || content.length() > MAX_RAW_CONTENT_LENGTH) {
            throw invalid("내용이 비어 있거나 너무 길어요");
        }
        String cleaned = sanitizer.sanitize(content);
        if (!sanitizer.hasText(cleaned)) {
            throw invalid("내용을 입력해 주세요");
        }
        if (sanitizer.textLength(cleaned) > PostContentSanitizer.MAX_TEXT_LENGTH) {
            throw invalid("내용은 " + PostContentSanitizer.MAX_TEXT_LENGTH + "자까지 쓸 수 있어요");
        }

        if (request.notice() && !admin) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "공지는 관리자만 쓸 수 있어요");
        }

        PostRegion region = regionResolver.resolve(
                request.sidoCode(), request.sigunguCode(), request.admCode());

        return postRepository.insert(userId, category, region, title, cleaned, request.notice());
    }

    /**
     * 게시글 상세. 열 때마다 조회수를 올린다.
     * userId는 비로그인이면 null. 수정은 작성자만, 삭제는 작성자 또는 관리자만 가능하다.
     */
    @Transactional
    public PostDetailResponse getDetail(long id, Long userId, boolean admin) {
        if (!postRepository.increaseViewCount(id)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "게시글을 찾을 수 없어요");
        }
        PostDetailRow row = postRepository.findDetail(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "게시글을 찾을 수 없어요"));

        boolean author = userId != null && userId == row.authorId();
        return new PostDetailResponse(
                row.id(), row.category(), row.notice(), row.title(), row.content(),
                row.sidoCode(), row.sigunguCode(), row.admCode(),
                row.sidoName(), row.sigunguName(), row.dongName(),
                row.authorNickname(), row.viewCount(), row.commentCount(),
                row.createdAt(), row.updatedAt(),
                author, author || admin);
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}