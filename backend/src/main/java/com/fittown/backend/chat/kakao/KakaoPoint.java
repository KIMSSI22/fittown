package com.fittown.backend.chat.kakao;

/** 이름으로 찾은 위치. 길찾기에 바로 쓰고 저장하지 않는다 */
public record KakaoPoint(String name, double lat, double lng) {
}