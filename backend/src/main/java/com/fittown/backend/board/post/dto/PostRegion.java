package com.fittown.backend.board.post.dto;

/** 게시글에 저장할 지역. 선택하지 않았으면 셋 다 null, 하위를 골랐으면 상위 코드도 채워져 있다 */
public record PostRegion(String sidoCode, String sigunguCode, String admCode) {

    public static final PostRegion NONE = new PostRegion(null, null, null);
}