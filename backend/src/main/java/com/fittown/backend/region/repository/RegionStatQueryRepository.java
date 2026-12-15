package com.fittown.backend.region.repository;

import com.fittown.backend.region.dto.RegionStatRow;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RegionStatQueryRepository {

    private final JdbcClient jdbc;

    public RegionStatQueryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 후보 동(활성)의 카테고리별 개수·밀도. sigunguCode 가 null 이면 시도 전체 */
    public List<RegionStatRow> findStats(String sidoCode, String sigunguCode) {
        StringBuilder sql = new StringBuilder("""
                SELECT r.adm_code, g.name AS sigungu_name, r.dong_name,
                       st.category_code, st.facility_count, st.density_per_km2
                FROM regions r
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                JOIN region_infra_stats st ON st.adm_code = r.adm_code
                WHERE r.is_active AND g.sido_code = :sidoCode
                """);
        if (sigunguCode != null) {
            sql.append(" AND r.sigungu_code = :sigunguCode");
        }

        JdbcClient.StatementSpec spec = jdbc.sql(sql.toString()).param("sidoCode", sidoCode);
        if (sigunguCode != null) {
            spec = spec.param("sigunguCode", sigunguCode);
        }

        return spec
                .query((rs, i) -> new RegionStatRow(
                        rs.getString("adm_code"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name"),
                        rs.getString("category_code"),
                        rs.getInt("facility_count"),
                        rs.getDouble("density_per_km2")))
                .list();
    }
}