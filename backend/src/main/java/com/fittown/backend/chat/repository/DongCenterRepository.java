package com.fittown.backend.chat.repository;

import com.fittown.backend.chat.dto.DongCenter;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DongCenterRepository {

    private final JdbcClient jdbc;

    public DongCenterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * 동별 생활 중심. 동의 가운데 점은 산이나 논일 수 있어서 편의점, 음식점의 평균 위치를 쓴다.
     * 편의점, 음식점이 하나도 없는 동만 대표 좌표(center_point)를 쓴다. sigunguCode가 null이면 시도 전체
     */
    public List<DongCenter> findCenters(String sidoCode, String sigunguCode) {
        return jdbc.sql("""
                SELECT adm_code, sigungu_name, dong_name, ST_Y(center) AS lat, ST_X(center) AS lng
                FROM (
                    SELECT r.adm_code, g.name AS sigungu_name, r.dong_name,
                           COALESCE((SELECT ST_Centroid(ST_Collect(f.location))
                                     FROM infra_facilities f
                                     WHERE f.adm_code = r.adm_code
                                       AND f.category_code IN ('CONVENIENCE', 'RESTAURANT')),
                                    r.center_point) AS center
                    FROM regions r
                    JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                    WHERE r.is_active AND g.sido_code = :sidoCode
                      AND (CAST(:sigunguCode AS varchar) IS NULL OR r.sigungu_code = :sigunguCode)
                ) t
                ORDER BY adm_code
                """)
                .param("sidoCode", sidoCode)
                .param("sigunguCode", sigunguCode)
                .query((rs, i) -> new DongCenter(
                        rs.getString("adm_code"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name"),
                        rs.getDouble("lat"),
                        rs.getDouble("lng")))
                .list();
    }
}