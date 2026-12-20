package com.fittown.backend.board.comment.dto;

/** 댓글 작성. 대댓글이면 parentId 에 부모 댓글 id, 최상위 댓글이면 null 이거나 생략 */
public record CommentCreateRequest(String content, Long parentId) {
}