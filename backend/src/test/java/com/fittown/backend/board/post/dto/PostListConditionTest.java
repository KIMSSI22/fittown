package com.fittown.backend.board.post.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class PostListConditionTest {

    private static PostListCondition withKeyword(String keyword) {
        return new PostListCondition(null, null, null, null, PostSearchType.ALL, keyword);
    }

    @Test
    void 검색어가_없으면_패턴도_없다() {
        assertNull(withKeyword(null).likePattern());
        assertNull(withKeyword("  ").likePattern());
    }

    @Test
    void 검색어_앞뒤에_와일드카드를_붙인다() {
        assertEquals("%둔산%", withKeyword("둔산").likePattern());
    }

    @Test
    void 특수문자는_글자_그대로_찾도록_막는다() {
        assertEquals("%100\\%\\_a\\\\b%", withKeyword("100%_a\\b").likePattern());
    }
}