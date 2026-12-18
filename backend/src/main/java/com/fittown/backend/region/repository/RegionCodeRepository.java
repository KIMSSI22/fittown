package com.fittown.backend.region.repository;

import com.fittown.backend.region.dto.SidoResponse;
import com.fittown.backend.region.dto.SigunguResponse;
import com.fittown.backend.region.dto.DongResponse;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RegionCodeRepository {

    private final JdbcClient jdbc;

    public RegionCodeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 활성 동이 하나라도 있는 시도만 */
    public List<SidoResponse> findSidos() {
        return jdbc.sql("""
                SELECT s.sido_code AS code, s.name
                FROM sidos s
                WHERE s.is_active
                  AND EXISTS (
                    SELECT 1
                    FROM sigungus g
                    JOIN regions r ON r.sigungu_code = g.sigungu_code
                    WHERE g.sido_code = s.sido_code AND g.is_active AND r.is_active
                  )
                ORDER BY s.sido_code
                """)
                .query((rs, i) -> new SidoResponse(rs.getString("code"), rs.getString("name")))
                .list();
    }

    /** 해당 시도 안에서 활성 동이 하나라도 있는 시군구만 */
    public List<SigunguResponse> findSigungus(String sidoCode) {
        return jdbc.sql("""
                SELECT g.sigungu_code AS code, g.name
                FROM sigungus g
                WHERE g.sido_code = :sidoCode
                  AND g.is_active
                  AND EXISTS (
                    SELECT 1 FROM regions r
                    WHERE r.sigungu_code = g.sigungu_code AND r.is_active
                  )
                ORDER BY g.sigungu_code
                """)
                .param("sidoCode", sidoCode)
                .query((rs, i) -> new SigunguResponse(rs.getString("code"), rs.getString("name")))
                .list();
    }

    /** 해당 시군구 안의 활성 동 (이름 가나다순) */
    public List<DongResponse> findDongs(String sigunguCode) {
        return jdbc.sql("""
                SELECT r.adm_code AS code, r.dong_name AS name
                FROM regions r
                WHERE r.sigungu_code = :sigunguCode
                  AND r.is_active
                ORDER BY r.dong_name, r.adm_code
                """)
                .param("sigunguCode", sigunguCode)
                .query((rs, i) -> new DongResponse(rs.getString("code"), rs.getString("name")))
                .list();
    }
}