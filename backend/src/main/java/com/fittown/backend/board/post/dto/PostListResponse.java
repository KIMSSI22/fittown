package com.fittown.backend.board.post.dto;

import java.util.List;

/**
 * 게시글 목록 응답.
 * notices는 조건과 상관없이 항상 같은 공지 목록, posts는 조건에 맞는 일반 글의 해당 페이지,
 * total은 조건에 맞는 일반 글의 전체 개수(공지 제외)다.
 */
public record PostListResponse(
        List<PostListItem> notices,
        List<PostListItem> posts,
        long total,
        int page,
        int size,
        int totalPages) {
}