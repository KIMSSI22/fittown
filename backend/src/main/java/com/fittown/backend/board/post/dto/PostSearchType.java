package com.fittown.backend.board.post.dto;

/** 검색 범위 */
public enum PostSearchType {
    ALL, TITLE, CONTENT;

    /** 비어 있으면 ALL, 알 수 없는 값이면 null */
    public static PostSearchType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return ALL;
        }
        for (PostSearchType type : values()) {
            if (type.name().equals(code.strip())) {
                return type;
            }
        }
        return null;
    }
}