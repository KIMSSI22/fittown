package com.fittown.backend.chat.repository;

import com.fittown.backend.chat.dto.ChatRegionResponse;
import com.fittown.backend.region.dto.CenterPoint;
import com.fittown.backend.region.dto.FacilityCounts;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ChatRegionRepository {

    private final JdbcClient jdbc;

    public ChatRegionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 동 하나의 이름, 대표 좌표, 경계, 시설 개수 */
    public Optional<ChatRegionResponse> find(String admCode) {
        return jdbc.sql("""
                SELECT r.adm_code, s.name AS sido_name, g.name AS sigungu_name, r.dong_name,
                       ST_Y(r.center_point) AS lat, ST_X(r.center_point) AS lng,
                       ST_AsGeoJSON(r.boundary_display, 6) AS boundary,
                       c.convenience, c.bus_stop, c.hospital, c.park, c.restaurant, c.cctv, c.police
                FROM regions r
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code
                JOIN sidos s ON s.sido_code = g.sido_code
                CROSS JOIN LATERAL (
                    SELECT SUM(facility_count) FILTER (WHERE category_code = 'CONVENIENCE') AS convenience,
                           SUM(facility_count) FILTER (WHERE category_code = 'BUS_STOP')    AS bus_stop,
                           SUM(facility_count) FILTER (WHERE category_code = 'HOSPITAL')    AS hospital,
                           SUM(facility_count) FILTER (WHERE category_code = 'PARK')        AS park,
                           SUM(facility_count) FILTER (WHERE category_code = 'RESTAURANT')  AS restaurant,
                           SUM(facility_count) FILTER (WHERE category_code = 'CCTV')        AS cctv,
                           SUM(facility_count) FILTER (WHERE category_code = 'POLICE')      AS police
                    FROM region_infra_stats
                    WHERE adm_code = r.adm_code
                ) c
                WHERE r.adm_code = :admCode AND r.is_active
                """)
                .param("admCode", admCode)
                .query((rs, i) -> new ChatRegionResponse(
                        rs.getString("adm_code"),
                        rs.getString("sido_name"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name"),
                        new CenterPoint(rs.getDouble("lat"), rs.getDouble("lng")),
                        // 시설이 없는 항목은 NULL이고, getInt는 NULL을 0으로 돌려준다
                        new FacilityCounts(rs.getInt("convenience"), rs.getInt("bus_stop"), rs.getInt("hospital"),
                                rs.getInt("park"), rs.getInt("restaurant"), rs.getInt("cctv"), rs.getInt("police")),
                        rs.getString("boundary")))
                .optional();
    }
}