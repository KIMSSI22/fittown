package com.fittown.backend.board.comment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

/** 댓글 한 개. 최상위 댓글에만 replies 가 있고, 대댓글 JSON 에는 replies 가 빠진다 */
public record CommentResponse(
        long id,
        String nickname,                                       // 삭제된 댓글이면 null
        @JsonProperty("isPostAuthor") boolean isPostAuthor,    // 이름을 고정하지 않으면 "postAuthor" 로 바뀔 수 있다
        String content,                                        // 삭제된 댓글이면 null
        boolean deleted,
        LocalDateTime createdAt,
        boolean canEdit,
        boolean canDelete,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<CommentResponse> replies) {
}