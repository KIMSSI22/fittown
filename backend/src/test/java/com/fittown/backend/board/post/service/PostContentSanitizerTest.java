package com.fittown.backend.board.post.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PostContentSanitizerTest {

    private final PostContentSanitizer sanitizer = new PostContentSanitizer();

    @Test
    void 스크립트는_지우고_본문은_남긴다() {
        String result = sanitizer.sanitize("<p>안녕</p><script>alert(1)</script>");

        assertTrue(result.contains("<p>안녕</p>"));
        assertFalse(result.contains("script"));
    }

    @Test
    void 이벤트_속성은_지운다() {
        String result = sanitizer.sanitize("<p onclick=\"x()\">a</p>");

        assertFalse(result.contains("onclick"));
        assertTrue(result.contains("a"));
    }

    @Test
    void javascript_링크는_지운다() {
        String result = sanitizer.sanitize("<a href=\"javascript:alert(1)\">x</a>");

        assertFalse(result.contains("javascript"));
    }

    @Test
    void https_링크는_남기고_안전한_속성을_붙인다() {
        String result = sanitizer.sanitize("<a href=\"https://example.com\">x</a>");

        assertTrue(result.contains("href=\"https://example.com\""));
        assertTrue(result.contains("rel=\"nofollow noopener noreferrer\""));
        assertTrue(result.contains("target=\"_blank\""));
    }

    @Test
    void 에디터_서식은_남긴다() {
        String result = sanitizer.sanitize(
                "<p><strong>a</strong> <em>b</em> <u>c</u></p><ul><li>d</li></ul><ol><li>e</li></ol>");

        assertTrue(result.contains("<strong>a</strong>"));
        assertTrue(result.contains("<em>b</em>"));
        assertTrue(result.contains("<u>c</u>"));
        assertTrue(result.contains("<ul><li>d</li></ul>"));
        assertTrue(result.contains("<ol><li>e</li></ol>"));
    }

    @Test
    void 이미지는_지운다() {
        String result = sanitizer.sanitize("<p>a</p><img src=\"https://x.com/y.png\" onerror=\"x()\">");

        assertFalse(result.contains("<img"));
    }

    @Test
    void 글자_수는_태그를_빼고_센다() {
        assertEquals(3, sanitizer.textLength("<p><strong>가나다</strong></p>"));
        assertEquals(3, sanitizer.textLength("<p>a&lt;b</p>")); // &lt; 는 한 글자
    }

    @Test
    void 글자가_없는_본문을_가려낸다() {
        assertFalse(sanitizer.hasText("<p></p>"));
        assertFalse(sanitizer.hasText("<p> </p><br>"));
        assertFalse(sanitizer.hasText(null));
        assertTrue(sanitizer.hasText("<p>a</p>"));
    }
}