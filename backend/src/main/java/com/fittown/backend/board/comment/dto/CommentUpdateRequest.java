package com.fittown.backend.board.comment.dto;

/** 댓글 수정. 내용 규칙은 작성과 같다 (앞뒤 공백을 뺀 1~500자) */
public record CommentUpdateRequest(String content) {
}