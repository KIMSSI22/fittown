package com.fittown.backend.region.repository;

import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 지역 비교에 필요한 값만 읽는다 (경계 GeoJSON은 읽지 않는다) */
@Repository
public class RegionCompareRepository {

    public record RegionName(String sidoName, String sigunguName, String dongName) {}

    private final JdbcClient jdbc;

    public RegionCompareRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<RegionName> findName(String admCode) {
        return jdbc.sql("""
                SELECT s.name AS sido_name, g.name AS sigungu_name, r.dong_name
                FROM regions r
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                JOIN sidos s ON s.sido_code = g.sido_code
                WHERE r.adm_code = :admCode AND r.is_active
                """)
                .param("admCode", admCode)
                .query((rs, i) -> new RegionName(
                        rs.getString("sido_name"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name")))
                .optional();
    }

    /** 점수에 쓰는 카테고리만 담는다 (POLICE 등은 건너뜀). 없는 카테고리는 계산할 때 0으로 본다 */
    public Map<ScoreCategory, CategoryStat> findStats(String admCode) {
        Map<ScoreCategory, CategoryStat> stats = new EnumMap<>(ScoreCategory.class);
        jdbc.sql("""
                SELECT category_code, facility_count, density_per_km2
                FROM region_infra_stats
                WHERE adm_code = :admCode
                """)
                .param("admCode", admCode)
                .query((rs, i) -> {
                    ScoreCategory category = ScoreCategory.fromCode(rs.getString("category_code"));
                    if (category != null) {
                        stats.put(category, new CategoryStat(
                                rs.getInt("facility_count"), rs.getDouble("density_per_km2")));
                    }
                    return category;
                })
                .list();
        return stats;
    }
}