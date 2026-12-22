package com.fittown.backend.route.repository;

import static java.util.stream.Collectors.joining;

import com.fittown.backend.route.dto.LatLng;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

// 길찾기에 필요한 값을 DB에서 꺼내기 (경로 주변 CCTV, 경찰)
@Repository
public class RouteQueryRepository {

    /** 경로에서 이 거리(m) 안에 있는 CCTV를 센다 */
    public static final int CCTV_RANGE_M = 30;
    /** 경로에서 이 거리(m) 안에 있는 경찰을 주변으로 본다 */
    public static final int POLICE_RANGE_M = 200;

    // 인덱스로 거를 때 쓰는 '도' 단위 범위. 대전 위도에서 1도는 세로 약 111km, 가로 약 90km 이므로
    // 미터 범위를 다 덮도록 넉넉하게 잡는다. (0.0004도 = 세로 약 44m / 0.0025도 = 세로 약 277m, 가로 약 225m)
    private static final double CCTV_DEGREES = 0.0004;
    private static final double POLICE_DEGREES = 0.0025;

    // - 먼저 경로 선에서 일정한 도 단위 안을 인덱스로 거르고, 정확한 미터 거리로 남긴다.
    //   경로 전체를 감싼 사각형으로 거르는 것보다 빠르다 (CCTV 30m 기준 약 9ms).
    private static final String NEAR_SQL = """
            WITH line AS (SELECT ST_GeomFromText(:wkt, 4326) AS g)
            SELECT ST_Y(f.location) AS lat, ST_X(f.location) AS lng
            FROM infra_facilities f, line
            WHERE f.category_code = :category
              AND ST_DWithin(f.location, line.g, :degrees)
              AND ST_DWithin(f.location::geography, line.g::geography, :meters)
            """;

    private final JdbcClient jdbc;

    public RouteQueryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 경로(점 2개 이상)에서 30m 안의 CCTV 위치 */
    public List<LatLng> findCctvsNear(List<LatLng> path) {
        return findNear(path, "CCTV", CCTV_DEGREES, CCTV_RANGE_M);
    }

    /** 경로(점 2개 이상)에서 200m 안의 경찰 위치 */
    public List<LatLng> findPoliceNear(List<LatLng> path) {
        return findNear(path, "POLICE", POLICE_DEGREES, POLICE_RANGE_M);
    }

    private List<LatLng> findNear(List<LatLng> path, String category, double degrees, int meters) {
        if (path.size() < 2) {
            return List.of();
        }
        // WKT 는 "경도 위도" 순서
        String wkt = path.stream()
                .map(p -> p.lng() + " " + p.lat())
                .collect(joining(", ", "LINESTRING(", ")"));
        return jdbc.sql(NEAR_SQL)
                .param("wkt", wkt)
                .param("category", category)
                .param("degrees", degrees)
                .param("meters", meters)
                .query((rs, n) -> new LatLng(rs.getDouble("lat"), rs.getDouble("lng")))
                .list();
    }
}