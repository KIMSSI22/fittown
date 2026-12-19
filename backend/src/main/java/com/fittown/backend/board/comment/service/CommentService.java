package com.fittown.backend.board.comment.service;

import com.fittown.backend.board.comment.dto.CommentPageResponse;
import com.fittown.backend.board.comment.dto.CommentResponse;
import com.fittown.backend.board.comment.dto.CommentRow;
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

    private void requirePost(long postId) {
        if (!repository.postExists(postId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "게시글을 찾을 수 없어요");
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