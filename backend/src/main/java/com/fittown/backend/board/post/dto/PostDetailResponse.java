package com.fittown.backend.board.post.dto;

import java.time.LocalDateTime;

/** 게시글 상세 응답. updatedAt은 수정한 적이 없으면 null */
public record PostDetailResponse(
        long id,
        String category,
        boolean notice,
        String title,
        String content,
        String sidoCode,
        String sigunguCode,
        String admCode,
        String sidoName,
        String sigunguName,
        String dongName,
        String authorNickname,
        int viewCount,
        int commentCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean canEdit,
        boolean canDelete) {
}