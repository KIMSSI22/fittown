package com.fittown.backend.board.post.dto;

/** 목록 조회 조건. 값이 null이면 그 조건은 적용하지 않는다 */
public record PostListCondition(
        PostCategory category,
        String sidoCode,
        String sigunguCode,
        String admCode,
        PostSearchType searchType,
        String keyword) {

    /** ILIKE에 쓸 패턴. 검색어 안의 \ % _ 는 글자 그대로 찾도록 막는다. 검색어가 없으면 null */
    public String likePattern() {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}