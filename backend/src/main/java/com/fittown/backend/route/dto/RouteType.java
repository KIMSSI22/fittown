package com.fittown.backend.route.dto;

/** 길찾기 결과 카드 종류 (화면에 이 순서로 보여 준다) */
public enum RouteType {
    SAFE,       // 안전 우선: 후보(추천, 대로 우선, 계단 제외) 중 안전 점수가 가장 높은 경로
    SHORTEST,   // 거리 우선: TMAP 최단 경로
    MAIN_ROAD   // 큰 길 우선: TMAP 대로 우선 경로
}