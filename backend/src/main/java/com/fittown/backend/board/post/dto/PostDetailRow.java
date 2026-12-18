package com.fittown.backend.board.post.dto;

import java.time.LocalDateTime;

/** 상세 조회 쿼리 결과. 응답으로 바로 내보내지 않고 서비스에서 PostDetailResponse로 바꾼다 */
public record PostDetailRow(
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
        long authorId,
        String authorNickname,
        int viewCount,
        int commentCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}