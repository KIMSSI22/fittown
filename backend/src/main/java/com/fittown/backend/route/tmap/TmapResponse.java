package com.fittown.backend.route.tmap;

import java.util.List;

/**
 * TMAP 보행자 경로 응답 (GeoJSON FeatureCollection) 중 필요한 부분만.
 * - Point 피처: 출발, 도착, 회전 지점. 첫 피처에 totalDistance, totalTime 이 있다
 * - LineString 피처: 경로 구간. distance(구간 거리), roadType(도로 종류)이 있다
 * - facilityType(지하보도 14, 횡단보도 15, 계단 17 등)은 Point 와 LineString 모두에 붙는다
 */
record TmapResponse(List<Feature> features) {

    record Feature(Geometry geometry, Properties properties) {
    }

    /** coordinates: Point 면 [경도, 위도], LineString 이면 [[경도, 위도], ...] */
    record Geometry(String type, List<Object> coordinates) {
    }

    record Properties(Integer totalDistance, Integer totalTime, String facilityType, Integer distance, Integer roadType) {
    }
}