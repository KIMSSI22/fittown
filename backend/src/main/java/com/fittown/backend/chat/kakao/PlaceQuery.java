package com.fittown.backend.chat.kakao;

import java.util.Map;

/**
 * 장소 이름 → 카카오 검색 조건.
 *
 * @param keyword      검색어. null이면 카테고리로만 검색
 * @param categoryCode 카카오 카테고리 코드. null이면 모든 종류에서 검색
 */
public record PlaceQuery(String keyword, String categoryCode) {

    /** 종류 전체를 찾는 말. 이름에 그 말이 없는 곳(예: 이마트)도 찾도록 카테고리로 검색한다 */
    private static final Map<String, String> CATEGORY_ONLY = Map.ofEntries(
            Map.entry("대형마트", "MT1"), Map.entry("마트", "MT1"),
            Map.entry("지하철역", "SW8"), Map.entry("지하철", "SW8"),
            Map.entry("학교", "SC4"), Map.entry("학원", "AC5"),
            Map.entry("은행", "BK9"), Map.entry("약국", "PM9"), Map.entry("카페", "CE7"));

    /** 이름으로 찾되 엉뚱한 결과(정류장, 주차장 등)를 줄이려고 종류도 함께 정하는 말 */
    private static final Map<String, String> KEYWORD_IN_CATEGORY = Map.ofEntries(
            Map.entry("유치원", "PS3"), Map.entry("어린이집", "PS3"),
            Map.entry("초등학교", "SC4"), Map.entry("중학교", "SC4"), Map.entry("고등학교", "SC4"),
            Map.entry("트레이더스", "MT1"), Map.entry("코스트코", "MT1"), Map.entry("이마트", "MT1"),
            Map.entry("홈플러스", "MT1"), Map.entry("롯데마트", "MT1"));

    public static PlaceQuery from(String placeKeyword) {
        String word = placeKeyword.replace(" ", "");
        if (CATEGORY_ONLY.containsKey(word)) {
            return new PlaceQuery(null, CATEGORY_ONLY.get(word));
        }
        return new PlaceQuery(placeKeyword.strip(), KEYWORD_IN_CATEGORY.get(word));
    }
}
