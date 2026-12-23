package com.fittown.backend.chat.dto;

import java.util.List;

/**
 * @param message 답변 문장
 * @param regions 추천한 동 (없으면 빈 목록)
 * @param notice  기준과 출처 안내 (없으면 null)
 */
public record ChatResponse(String message, List<Region> regions, String notice) {

    /** @param reason 추천 이유. 예: "1km 안에 6곳, 가장 가까운 곳은 240m (OO유치원)" */
    public record Region(String admCode, String sigunguName, String dongName, String reason) {
    }

    public static ChatResponse text(String message) {
        return new ChatResponse(message, List.of(), null);
    }
}