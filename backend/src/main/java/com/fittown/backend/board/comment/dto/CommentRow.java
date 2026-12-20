package com.fittown.backend.board.comment.dto;

import java.time.LocalDateTime;

/** DB에서 읽은 댓글 한 줄. 화면에 내보내기 전에 서비스가 CommentResponse 로 바꾼다 */
public record CommentRow(
        long id,
        Long parentId,          // 최상위 댓글이면 null
        long userId,
        String nickname,        // 탈퇴한 회원이면 "탈퇴한 사용자"
        boolean postAuthor,     // 댓글 작성자가 그 글의 작성자인지
        String content,
        boolean deleted,
        LocalDateTime createdAt) {
}