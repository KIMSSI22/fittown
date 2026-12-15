package com.fittown.backend.region.repository;

import com.fittown.backend.region.dto.RegionGeometry;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RegionGeometryRepository {

    private final JdbcClient jdbc;

    public RegionGeometryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 추천된 동들의 시도명, 대표 좌표, 경계(GeoJSON, 소수점 6자리) */
    public List<RegionGeometry> findByAdmCodes(List<String> admCodes) {
        return jdbc.sql("""
                SELECT r.adm_code,
                       s.name AS sido_name,
                       ST_Y(r.center_point) AS lat,
                       ST_X(r.center_point) AS lng,
                       ST_AsGeoJSON(r.boundary_display, 6) AS boundary
                FROM regions r
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                JOIN sidos s ON s.sido_code = g.sido_code
                WHERE r.adm_code IN (:admCodes)
                """)
                .param("admCodes", admCodes)
                .query((rs, i) -> new RegionGeometry(
                        rs.getString("adm_code"),
                        rs.getString("sido_name"),
                        rs.getDouble("lat"),
                        rs.getDouble("lng"),
                        rs.getString("boundary")))
                .list();
    }
}