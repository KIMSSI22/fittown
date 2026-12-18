package com.fittown.backend.board.post.service;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostDetailResponse;
import com.fittown.backend.board.post.dto.PostDetailRow;
import com.fittown.backend.board.post.dto.PostOwner;
import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostEditRepository;
import com.fittown.backend.board.post.repository.PostRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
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
    private final PostEditRepository postEditRepository;

    public PostService(PostRepository postRepository, PostRegionResolver regionResolver,
                       PostContentSanitizer sanitizer, PostEditRepository postEditRepository) {
        this.postRepository = postRepository;
        this.regionResolver = regionResolver;
        this.sanitizer = sanitizer;
        this.postEditRepository = postEditRepository;
    }

    /** 검증과 정리가 끝난 입력 */
    private record ValidPost(PostCategory category, String title, String content, PostRegion region) {
    }

    /** 게시글을 작성하고 새 글의 id를 돌려준다. 공지는 관리자만 가능 */
    public long create(long userId, boolean admin, PostCreateRequest request) {
        ValidPost post = validate(request);

        if (request.notice() && !admin) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "공지는 관리자만 쓸 수 있어요");
        }

        return postRepository.insert(userId, post.category(), post.region(),
                post.title(), post.content(), request.notice());
    }

    /** 게시글 상세. 열 때마다 조회수를 올린다 */
    @Transactional
    public PostDetailResponse getDetail(long id, Long userId, boolean admin) {
        return getDetail(id, userId, admin, true);
    }

    /**
     * 게시글 상세. countView가 false면 조회수를 올리지 않는다(수정 화면이 기존 내용을 불러올 때).
     * userId는 비로그인이면 null. 수정은 작성자만, 삭제는 작성자 또는 관리자만 가능하다.
     */
    @Transactional
    public PostDetailResponse getDetail(long id, Long userId, boolean admin, boolean countView) {
        if (countView && !postRepository.increaseViewCount(id)) {
            throw notFound();
        }
        PostDetailRow row = postRepository.findDetail(id).orElseThrow(PostService::notFound);

        boolean author = userId != null && userId == row.authorId();
        return new PostDetailResponse(
                row.id(), row.category(), row.notice(), row.title(), row.content(),
                row.sidoCode(), row.sigunguCode(), row.admCode(),
                row.sidoName(), row.sigunguName(), row.dongName(),
                row.authorNickname(), row.viewCount(), row.commentCount(),
                row.createdAt(), row.updatedAt(),
                author, author || admin);
    }

    /** 게시글 수정. 작성자만 가능하고, 공지 여부를 바꾸는 것은 관리자만 가능하다 */
    @Transactional
    public void update(long id, long userId, boolean admin, PostCreateRequest request) {
        PostOwner owner = postEditRepository.findOwner(id).orElseThrow(PostService::notFound);
        if (owner.authorId() != userId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인이 쓴 글만 수정할 수 있어요");
        }
        if (request.notice() != owner.notice() && !admin) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "공지 여부는 관리자만 바꿀 수 있어요");
        }

        ValidPost post = validate(request);
        if (!postEditRepository.update(id, post.category(), post.region(),
                post.title(), post.content(), request.notice())) {
            throw notFound();
        }
    }

    /** 게시글 삭제. 작성자 또는 관리자만 가능하다 */
    @Transactional
    public void delete(long id, long userId, boolean admin) {
        PostOwner owner = postEditRepository.findOwner(id).orElseThrow(PostService::notFound);
        if (owner.authorId() != userId && !admin) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인이 쓴 글만 삭제할 수 있어요");
        }
        if (!postEditRepository.softDelete(id)) {
            throw notFound();
        }
    }

    /** 말머리, 제목, 본문, 지역을 확인하고 정리한다. 작성과 수정이 같이 쓴다 */
    private ValidPost validate(PostCreateRequest request) {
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

        PostRegion region = regionResolver.resolve(
                request.sidoCode(), request.sigunguCode(), request.admCode());
        return new ValidPost(category, title, cleaned, region);
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }

    private static BusinessException notFound() {
        return new BusinessException(ErrorCode.NOT_FOUND, "게시글을 찾을 수 없어요");
    }
}