package com.fittown.backend.chat.kakao;

/** 카카오 장소 검색 결과 한 곳. 화면에 바로 보여 주기만 하고 저장하지 않는다 */
public record KakaoPlace(String name, int distanceM) {
}
