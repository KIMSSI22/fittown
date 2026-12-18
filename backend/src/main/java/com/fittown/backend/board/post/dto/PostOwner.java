package com.fittown.backend.board.post.dto;

/** 수정/삭제 권한 확인용. 삭제되지 않은 글의 작성자와 공지 여부 */
public record PostOwner(long authorId, boolean notice) {
}