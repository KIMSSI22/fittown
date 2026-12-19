package com.fittown.backend.board.comment.service;

import com.fittown.backend.board.comment.dto.CommentCreateRequest;
import com.fittown.backend.board.comment.dto.CommentInfo;
import com.fittown.backend.board.comment.dto.CommentPageResponse;
import com.fittown.backend.board.comment.dto.CommentResponse;
import com.fittown.backend.board.comment.dto.CommentRow;
import com.fittown.backend.board.comment.dto.CommentUpdateRequest;
import com.fittown.backend.board.comment.repository.CommentRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class CommentService {

    public static final int MAX_SIZE = 50;
    public static final int MAX_LENGTH = 500;

    private final CommentRepository repository;

    public CommentService(CommentRepository repository) {
        this.repository = repository;
    }

    /**
     * 최상위 댓글 size 개와 각자의 대댓글. page는 1부터이고, 잘못된 page/size는 범위 안으로 맞춘다.
     * userId 가 null 이면 로그아웃 상태라 수정/삭제 버튼을 모두 닫는다.
     */
    public CommentPageResponse list(long postId, int page, int size, Long userId, boolean admin) {
        requirePost(postId);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);

        long totalCount = repository.countAlive(postId);
        long topLevelTotal = repository.countVisibleTopLevel(postId);
        long offset = (long) (safePage - 1) * safeSize;
        boolean hasNext = offset + safeSize < topLevelTotal;

        // 범위를 넘은 페이지는 조회하지 않는다 (아주 큰 page 로 OFFSET 이 넘치는 것도 막는다)
        List<CommentRow> topLevel = offset >= topLevelTotal
                ? List.of()
                : repository.findTopLevel(postId, safeSize, (int) offset);

        Map<Long, List<CommentResponse>> repliesByParent = repository
                .findReplies(topLevel.stream().map(CommentRow::id).toList())
                .stream()
                .collect(Collectors.groupingBy(CommentRow::parentId,
                        Collectors.mapping(r -> toResponse(r, userId, admin, null), Collectors.toList())));

        List<CommentResponse> comments = topLevel.stream()
                .map(c -> toResponse(c, userId, admin, repliesByParent.getOrDefault(c.id(), List.of())))
                .toList();

        return new CommentPageResponse(totalCount, topLevelTotal, safePage, safeSize, hasNext, comments);
    }

    /** 작성. 검사 순서: 글 존재(404) → 내용 1~500자(400) → 부모 댓글(400). 새 댓글 id를 돌려준다 */
    public long create(long postId, long userId, CommentCreateRequest request) {
        requirePost(postId);
        String content = validContent(request == null ? null : request.content());
        Long parentId = request == null ? null : request.parentId();
        if (parentId != null) {
            checkParent(postId, parentId);
        }
        return repository.insert(postId, userId, parentId, content);
    }

    /** 수정. 검사 순서: 없거나 삭제된 댓글(404) → 본인 댓글인지(403) → 내용 1~500자(400) */
    public void update(long id, long userId, CommentUpdateRequest request) {
        CommentInfo comment = repository.findInfo(id)
                .filter(c -> !c.deleted())
                .orElseThrow(CommentService::commentNotFound);
        if (comment.userId() != userId) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인 댓글만 수정할 수 있어요");
        }
        String content = validContent(request == null ? null : request.content());
        repository.updateContent(id, content);
    }

    /** 삭제. 본인과 관리자만(403). 이미 삭제된 댓글은 오류 없이 넘어간다 (더블클릭에도 안전) */
    public void delete(long id, long userId, boolean admin) {
        CommentInfo comment = repository.findInfo(id)
                .orElseThrow(CommentService::commentNotFound);
        if (comment.userId() != userId && !admin) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "본인 댓글만 삭제할 수 있어요");
        }
        if (comment.deleted()) {
            return;
        }
        repository.softDelete(id);
    }

    private static BusinessException commentNotFound() {
        return new BusinessException(ErrorCode.NOT_FOUND, "댓글을 찾을 수 없어요");
    }

    private void requirePost(long postId) {
        if (!repository.postExists(postId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "게시글을 찾을 수 없어요");
        }
    }

    /** 앞뒤 공백을 뺀 1~500자. 일반 텍스트로 저장하고, 화면에서는 Vue 가 이스케이프한다 */
    static String validContent(String content) {
        String trimmed = content == null ? "" : content.strip();
        if (trimmed.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "댓글 내용을 입력해 주세요");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "댓글은 " + MAX_LENGTH + "자까지 쓸 수 있어요");
        }
        return trimmed;
    }

    /** 답글은 같은 글의, 삭제되지 않은 최상위 댓글에만 달 수 있다 (1단계까지) */
    private void checkParent(long postId, long parentId) {
        CommentInfo parent = repository.findInfo(parentId)
                .filter(p -> p.postId() == postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "답글을 달 댓글을 찾을 수 없어요"));
        if (parent.parentId() != null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "답글에는 답글을 달 수 없어요");
        }
        if (parent.deleted()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "삭제된 댓글에는 답글을 달 수 없어요");
        }
    }

    /**
     * 삭제된 댓글은 작성자와 내용을 숨긴 자리표시로 바꾼다.
     * 수정은 본인만, 삭제는 본인과 관리자만. replies 는 대댓글이면 null (JSON 에서 빠진다)
     */
    static CommentResponse toResponse(CommentRow row, Long userId, boolean admin, List<CommentResponse> replies) {
        if (row.deleted()) {
            return new CommentResponse(row.id(), null, false, null, true, row.createdAt(),
                    false, false, replies);
        }
        boolean loggedIn = userId != null;
        boolean mine = loggedIn && userId == row.userId();
        return new CommentResponse(row.id(), row.nickname(), row.postAuthor(), row.content(), false,
                row.createdAt(), mine, mine || (loggedIn && admin), replies);
    }
}