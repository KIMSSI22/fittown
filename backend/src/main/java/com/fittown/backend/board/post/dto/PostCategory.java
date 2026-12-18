package com.fittown.backend.board.post.dto;

/** 게시글 말머리. DB의 category CHECK 값과 같아야 한다 */
public enum PostCategory {
    COMPARE, TRANSPORT, PARKING, SCHOOL, LIVING, ETC;

    /** 코드에 맞는 말머리. 없거나 잘못된 값이면 null */
    public static PostCategory fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (PostCategory category : values()) {
            if (category.name().equals(code.strip())) {
                return category;
            }
        }
        return null;
    }
}