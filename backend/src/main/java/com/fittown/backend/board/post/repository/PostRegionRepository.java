package com.fittown.backend.board.post.repository;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 게시글 지역 검증용 조회 */
@Repository
public class PostRegionRepository {

    private final JdbcClient jdbc;

    public PostRegionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 활성 동이 속한 시군구 코드. 없거나 비활성이면 비어 있다 */
    public Optional<String> findSigunguCodeOfDong(String admCode) {
        return jdbc.sql("""
                SELECT r.sigungu_code
                FROM regions r
                JOIN sigungus g ON g.sigungu_code = r.sigungu_code AND g.is_active
                WHERE r.adm_code = :admCode AND r.is_active
                """)
                .param("admCode", admCode)
                .query(String.class)
                .optional();
    }

    /** 활성 시군구가 속한 시도 코드. 없거나 비활성이면 비어 있다 */
    public Optional<String> findSidoCodeOfSigungu(String sigunguCode) {
        return jdbc.sql("""
                SELECT g.sido_code
                FROM sigungus g
                JOIN sidos s ON s.sido_code = g.sido_code AND s.is_active
                WHERE g.sigungu_code = :sigunguCode AND g.is_active
                """)
                .param("sigunguCode", sigunguCode)
                .query(String.class)
                .optional();
    }

    public boolean sidoExists(String sidoCode) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM sidos WHERE sido_code = :sidoCode AND is_active)")
                .param("sidoCode", sidoCode)
                .query(Boolean.class)
                .single();
    }
}