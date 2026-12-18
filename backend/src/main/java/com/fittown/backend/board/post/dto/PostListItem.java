package com.fittown.backend.board.post.dto;

import java.time.LocalDateTime;

/** 목록의 한 줄. 새 글(N) 표시는 화면에서 createdAt으로 계산한다 */
public record PostListItem(
        long id,
        String category,
        boolean notice,
        String title,
        String authorNickname,
        int commentCount,
        int viewCount,
        LocalDateTime createdAt,
        String sidoName,
        String sigunguName,
        String dongName) {
}