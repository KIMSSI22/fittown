package com.fittown.backend.board.post.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

/**
 * 게시글 본문(에디터 HTML) 처리. 저장 전에 허용한 태그만 남기고, 글자 수는 태그를 뺀 글자로 센다.
 * 허용: 문단/줄바꿈, 굵게, 기울임, 밑줄, 목록, 링크(http, https, mailto). 이미지는 허용하지 않는다.
 */
@Component
public class PostContentSanitizer {

    public static final int MAX_TEXT_LENGTH = 3000;

    private static final Safelist SAFELIST = new Safelist()
            .addTags("p", "br", "strong", "b", "em", "i", "u", "ul", "ol", "li", "a")
            .addAttributes("a", "href")
            .addProtocols("a", "href", "http", "https", "mailto")
            .addEnforcedAttribute("a", "rel", "nofollow noopener noreferrer")
            .addEnforcedAttribute("a", "target", "_blank");

    /** 허용하지 않은 태그와 속성(스크립트, 이벤트 속성, javascript: 링크 등)을 지운 HTML */
    public String sanitize(String html) {
        return Jsoup.clean(html == null ? "" : html, "", SAFELIST,
                new Document.OutputSettings().prettyPrint(false));
    }

    /** 태그를 뺀 글자 수 */
    public int textLength(String html) {
        return Jsoup.parse(html == null ? "" : html).text().length();
    }

    /** 태그를 빼고 남는 글자가 있는지 (예: "<p></p>"는 false) */
    public boolean hasText(String html) {
        return !Jsoup.parse(html == null ? "" : html).text().isBlank();
    }
}