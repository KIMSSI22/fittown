package com.fittown.backend.board.post.dto;

/** 게시글 작성 요청. 지역은 가장 낮은 단계만 보내도 된다 */
public record PostCreateRequest(
        String category,
        String sidoCode,
        String sigunguCode,
        String admCode,
        String title,
        String content,
        boolean notice) {
}