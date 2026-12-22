// 위치 분석에 필요한 값을 DB에서 꺼내기 (소속 행정동, 카테고리별 500m 안 개수와 가장 가까운 시설)

package com.fittown.backend.location.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class LocationQueryRepository {

    /** 카테고리 하나의 조회 결과. 시설이 하나도 없으면 nearest 값들이 null */
    public record CategoryRow(String code, String name, int countWithin500m,
                              Long nearestId, String nearestName, Double nearestLat, Double nearestLng,
                              Integer straightDistanceM) {
    }

    public record RegionRow(String admCode, String dongName) {
    }

    private static final String REGION_SQL = """
            SELECT r.adm_code, r.dong_name
            FROM regions r
            WHERE r.is_active
              AND ST_Contains(r.boundary, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326))
            LIMIT 1
            """;

    // - 500m 안 개수: geography 로 바꾸면 인덱스를 못 타서 느리다 (약 310ms).
    //   그래서 사각형(&&)으로 먼저 거르고 정확한 미터 거리로 센다 (약 20ms).
    //   0.007도는 대전 위도에서 가로 약 620m, 세로 약 780m 라서 500m 원을 다 덮는다.
    // - 가장 가까운 시설: <-> 는 경위도 '도' 단위 거리라 미터 순서와 조금 다를 수 있다.
    //   인덱스로 후보 5곳을 뽑고, 그중 미터 거리가 가장 짧은 곳을 고른다.
    // - 모든 분류를 조회한다. 지도 필터 버튼에 보일지(is_filter_visible)와는 관계가 없고,
    //   서비스가 필요한 분류(편의점~음식점, CCTV, 경찰)만 골라 쓴다.
    private static final String NEARBY_SQL = """
            WITH p AS (SELECT ST_SetSRID(ST_MakePoint(:lng, :lat), 4326) AS g)
            SELECT c.code, c.name,
                   (SELECT count(*)
                    FROM infra_facilities f
                    WHERE f.category_code = c.code
                      AND f.location && ST_Expand(p.g, 0.007)
                      AND ST_DWithin(f.location::geography, p.g::geography, 500)) AS cnt500,
                   n.id, n.name AS nearest_name, n.lat, n.lng, n.dist_m
            FROM infra_categories c
            CROSS JOIN p
            LEFT JOIN LATERAL (
                SELECT k.id, k.name, ST_Y(k.location) AS lat, ST_X(k.location) AS lng,
                       round(ST_Distance(k.location::geography, p.g::geography))::int AS dist_m
                FROM (SELECT f.id, f.name, f.location
                      FROM infra_facilities f
                      WHERE f.category_code = c.code
                      ORDER BY f.location <-> p.g
                      LIMIT 5) k
                ORDER BY dist_m
                LIMIT 1
            ) n ON true
            """;

    private final JdbcClient jdbc;

    public LocationQueryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<RegionRow> findRegion(double lat, double lng) {
        return jdbc.sql(REGION_SQL)
                .param("lat", lat).param("lng", lng)
                .query((rs, n) -> new RegionRow(rs.getString("adm_code"), rs.getString("dong_name")))
                .optional();
    }

    public List<CategoryRow> findNearby(double lat, double lng) {
        return jdbc.sql(NEARBY_SQL)
                .param("lat", lat).param("lng", lng)
                .query((rs, n) -> new CategoryRow(
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getInt("cnt500"),
                        rs.getObject("id", Long.class),
                        rs.getString("nearest_name"),
                        rs.getObject("lat", Double.class),
                        rs.getObject("lng", Double.class),
                        rs.getObject("dist_m", Integer.class)))
                .list();
    }
}
