package com.fittown.backend.route.dto;

import java.util.List;

/**
 * 도보 경로 한 개의 결과.
 *
 * @param distanceM      총 거리 (m)
 * @param timeSec        총 시간 (초)
 * @param path           지도에 그릴 경로 좌표 (출발 → 도착 순서)
 * @param underpassCount 지하보도 구간 수
 * @param stairsCount    계단 구간 수
 * @param crosswalkCount 횡단보도 구간 수
 * @param mainRoadM      큰길(roadType 21) 구간 거리 합 (m). 안전 점수의 큰길 비율 계산용
 */
public record WalkRoute(
        int distanceM,
        int timeSec,
        List<LatLng> path,
        int underpassCount,
        int stairsCount,
        int crosswalkCount,
        int mainRoadM) {
}