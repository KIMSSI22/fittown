package com.fittown.backend.route.repository;

import static java.util.stream.Collectors.joining;

import com.fittown.backend.route.dto.LatLng;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// 길찾기에 필요한 값을 DB에서 꺼내기 (경로 주변 CCTV)
@Repository
public class RouteQueryRepository {

    /** 경로에서 이 거리(m) 안에 있는 CCTV를 센다 */
    public static final int CCTV_RANGE_M = 30;

    // - 먼저 경로 선에서 0.0004도 안(대전 위도에서 세로 약 44m, 가로 약 36m)을 인덱스로 거르고,
    //   정확한 미터 거리로 30m 안만 남긴다. 경로 전체를 감싼 사각형으로 거르는 것보다 빠르다 (약 9ms).
    private static final String CCTV_SQL = """
            WITH line AS (SELECT ST_GeomFromText(:wkt, 4326) AS g)
            SELECT ST_Y(f.location) AS lat, ST_X(f.location) AS lng
            FROM infra_facilities f, line
            WHERE f.category_code = 'CCTV'
              AND ST_DWithin(f.location, line.g, 0.0004)
              AND ST_DWithin(f.location::geography, line.g::geography, :meters)
            """;

    private final JdbcClient jdbc;

    public RouteQueryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 경로(점 2개 이상)에서 30m 안의 CCTV 위치 */
    public List<LatLng> findCctvsNear(List<LatLng> path) {
        if (path.size() < 2) {
            return List.of();
        }
        // WKT 는 "경도 위도" 순서
        String wkt = path.stream()
                .map(p -> p.lng() + " " + p.lat())
                .collect(joining(", ", "LINESTRING(", ")"));
        return jdbc.sql(CCTV_SQL)
                .param("wkt", wkt)
                .param("meters", CCTV_RANGE_M)
                .query((rs, n) -> new LatLng(rs.getDouble("lat"), rs.getDouble("lng")))
                .list();
    }
}