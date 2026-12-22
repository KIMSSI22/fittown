package com.fittown.backend.region.repository;

import com.fittown.backend.region.dto.CenterPoint;
import com.fittown.backend.region.dto.FacilityCounts;
import com.fittown.backend.region.dto.SavedRegionResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SavedRegionRepository {

    private final JdbcClient jdbc;

    public SavedRegionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 저장할 수 있는 지역인지 (존재하고 활성) */
    public boolean regionExists(String admCode) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM regions WHERE adm_code = :admCode AND is_active)")
                .param("admCode", admCode)
                .query(Boolean.class)
                .single();
    }

    public boolean exists(long userId, String admCode) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM saved_regions WHERE user_id = :userId AND adm_code = :admCode)")
                .param("userId", userId)
                .param("admCode", admCode)
                .query(Boolean.class)
                .single();
    }

    public int count(long userId) {
        return jdbc.sql("SELECT count(*) FROM saved_regions WHERE user_id = :userId")
                .param("userId", userId)
                .query(Integer.class)
                .single();
    }

    /** 같은 지역이 이미 있으면 DuplicateKeyException (uk_saved_region) */
    public void insert(long userId, String admCode) {
        jdbc.sql("INSERT INTO saved_regions (user_id, adm_code) VALUES (:userId, :admCode)")
                .param("userId", userId)
                .param("admCode", admCode)
                .update();
    }

    /** 지운 행 수. 저장돼 있지 않았다면 0 */
    public int delete(long userId, String admCode) {
        return jdbc.sql("DELETE FROM saved_regions WHERE user_id = :userId AND adm_code = :admCode")
                .param("userId", userId)
                .param("admCode", admCode)
                .update();
    }

    private record Row(String admCode, String sidoName, String sigunguName, String dongName,
                       double lat, double lng, String boundary) {}

    private record CountRow(String admCode, String categoryCode, int count) {}

    /** 내 저장 목록 (최근 저장 순). 시설 개수와 경계 포함 */
    public List<SavedRegionResponse> findAll(long userId) {
        List<Row> rows = jdbc.sql("""
                SELECT sr.adm_code, s.name AS sido_name, g.name AS sigungu_name, r.dong_name,
                       ST_Y(r.center_point) AS lat, ST_X(r.center_point) AS lng,
                       ST_AsGeoJSON(r.boundary_display, 6) AS boundary
                FROM saved_regions sr
                JOIN regions r ON r.adm_code = sr.adm_code
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                JOIN sidos s ON s.sido_code = g.sido_code
                WHERE sr.user_id = :userId
                ORDER BY sr.created_at DESC, sr.id DESC
                """)
                .param("userId", userId)
                .query((rs, i) -> new Row(
                        rs.getString("adm_code"),
                        rs.getString("sido_name"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name"),
                        rs.getDouble("lat"),
                        rs.getDouble("lng"),
                        rs.getString("boundary")))
                .list();
        if (rows.isEmpty()) {
            return List.of();
        }

        List<String> codes = rows.stream().map(Row::admCode).toList();
        List<CountRow> countRows = jdbc.sql("""
                SELECT adm_code, category_code, facility_count
                FROM region_infra_stats
                WHERE adm_code IN (:codes)
                """)
                .param("codes", codes)
                .query((rs, i) -> new CountRow(
                        rs.getString("adm_code"), rs.getString("category_code"), rs.getInt("facility_count")))
                .list();

        Map<String, Map<String, Integer>> counts = new HashMap<>();
        for (CountRow c : countRows) {
            counts.computeIfAbsent(c.admCode(), k -> new HashMap<>()).put(c.categoryCode(), c.count());
        }

        return rows.stream()
                .map(r -> {
                    Map<String, Integer> byCategory = counts.getOrDefault(r.admCode(), Map.of());
                    FacilityCounts facilityCounts = new FacilityCounts(
                            byCategory.getOrDefault("CONVENIENCE", 0),
                            byCategory.getOrDefault("BUS_STOP", 0),
                            byCategory.getOrDefault("HOSPITAL", 0),
                            byCategory.getOrDefault("PARK", 0),
                            byCategory.getOrDefault("RESTAURANT", 0),
                            byCategory.getOrDefault("CCTV", 0),
                            byCategory.getOrDefault("POLICE", 0));
                    return new SavedRegionResponse(
                            r.admCode(), r.sidoName(), r.sigunguName(), r.dongName(),
                            new CenterPoint(r.lat(), r.lng()), facilityCounts, r.boundary());
                })
                .toList();
    }
}