package com.fittown.backend.board.comment.dto;

import java.util.List;

/** 댓글 목록 한 페이지 (최상위 댓글 size 개 + 각자의 대댓글) */
public record CommentPageResponse(
        long totalCount,       // 삭제되지 않은 댓글과 대댓글의 합. 화면의 "댓글 N"
        long topLevelTotal,    // 목록에 보이는 최상위 댓글 수 (삭제 자리표시 포함)
        int page,
        int size,
        boolean hasNext,
        List<CommentResponse> comments) {
}