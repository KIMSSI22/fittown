package com.fittown.backend.route.dto;

import java.util.List;

/**
 * 길찾기 결과. routes 는 안전 우선, 거리 우선, 큰 길 우선 순서로 3개.
 * 경로 좌표는 TMAP 결과라 저장하지 않고 응답으로만 보낸다.
 */
public record RouteSearchResponse(List<RouteCard> routes) {

    /**
     * @param type           카드 종류
     * @param distanceM      총 거리 (m)
     * @param timeSec        예상 시간 (초)
     * @param safetyScore    안전 점수 (0~100, 경로 주변 CCTV 밀도와 큰길 비율에 경찰 가산점)
     * @param cctvCount      경로에서 30m 안의 CCTV 수
     * @param policeCount    경로에서 200m 안의 경찰 수
     * @param crosswalkCount 횡단보도 수
     * @param stairsCount    계단 수
     * @param underpassCount 지하보도 수
     * @param path           지도에 그릴 경로 좌표 (출발 → 도착)
     * @param cctvs          경로 주변 CCTV 위치 (지도 표시용)
     * @param polices        경로 주변 경찰 위치 (지도 표시용)
     */
    public record RouteCard(
            RouteType type,
            int distanceM,
            int timeSec,
            int safetyScore,
            int cctvCount,
            int policeCount,
            int crosswalkCount,
            int stairsCount,
            int underpassCount,
            List<LatLng> path,
            List<LatLng> cctvs,
            List<LatLng> polices) {
    }
}