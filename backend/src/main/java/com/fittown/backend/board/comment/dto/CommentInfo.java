package com.fittown.backend.board.comment.dto;

/** 답글, 수정, 삭제 전에 확인하는 댓글 정보 (삭제되지 않은 글의 댓글만) */
public record CommentInfo(
        long id,
        long postId,
        Long parentId,      // 최상위 댓글이면 null
        long userId,
        boolean deleted) {
}