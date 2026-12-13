// 지도 영역 안의 시설을 DB에서 꺼내기 

package com.fittown.backend.infra.repository;

import com.fittown.backend.infra.dto.FacilityResponse;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class InfraFacilityQueryRepository {

    // && 는 사각형 겹침 검사라 GIST 인덱스(sp_facility_location)를 탄다.
    // 지도 필터에 노출되는 카테고리(is_filter_visible)만 조회한다. POLICE 는 제외된다.
    private static final String SQL = """
            SELECT f.id, f.category_code, f.name, f.address,
                   ST_Y(f.location) AS lat, ST_X(f.location) AS lng
            FROM infra_facilities f
            JOIN infra_categories c ON c.code = f.category_code AND c.is_filter_visible
            WHERE f.category_code IN (:codes)
              AND f.location && ST_MakeEnvelope(:swLng, :swLat, :neLng, :neLat, 4326)
            ORDER BY f.id
            LIMIT :limit
            """;

    private final JdbcClient jdbc;

    public InfraFacilityQueryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<FacilityResponse> findInBounds(List<String> categories,
                                               double swLat, double swLng,
                                               double neLat, double neLng, int limit) {
        return jdbc.sql(SQL)
                .param("codes", categories)
                .param("swLat", swLat).param("swLng", swLng)
                .param("neLat", neLat).param("neLng", neLng)
                .param("limit", limit)
                .query((rs, n) -> new FacilityResponse(
                        rs.getLong("id"),
                        rs.getString("category_code"),
                        rs.getString("name"),
                        rs.getString("address"),
                        rs.getDouble("lat"),
                        rs.getDouble("lng")))
                .list();
    }
}