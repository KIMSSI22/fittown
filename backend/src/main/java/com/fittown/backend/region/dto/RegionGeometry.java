// RegionGeometry.java  (DB 조회용, 응답에는 직접 나가지 않음)
package com.fittown.backend.region.dto;

public record RegionGeometry(String admCode, String sidoName, double lat, double lng, String boundary) {}