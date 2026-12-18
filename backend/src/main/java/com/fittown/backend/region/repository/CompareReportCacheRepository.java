package com.fittown.backend.region.repository;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * AI 지역 비교 리포트 캐시 (compare_report_cache).
 * 두 지역은 코드 순서(a < b)로 정렬해서 넣고 찾는다. 현재 데이터 버전과 같은 것만 유효하다.
 */
@Repository
public class CompareReportCacheRepository {

    public static final int RETENTION_DAYS = 30;

    private final JdbcClient jdbc;

    public CompareReportCacheRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 현재 데이터 버전 = data_versions 의 가장 큰 id. 행이 없으면 비어 있다 */
    public Optional<Integer> currentVersion() {
        return jdbc.sql("SELECT id FROM data_versions ORDER BY id DESC LIMIT 1")
                .query(Integer.class)
                .optional();
    }

    /** codeA < codeB 로 정렬된 상태로 넘겨야 한다 */
    public Optional<String> find(String codeA, String codeB, int versionId) {
        return jdbc.sql("""
                SELECT report FROM compare_report_cache
                WHERE adm_code_a = :a AND adm_code_b = :b AND version_id = :version
                """)
                .param("a", codeA)
                .param("b", codeB)
                .param("version", versionId)
                .query(String.class)
                .optional();
    }

    /** 같은 조합이 동시에 들어와도 먼저 들어간 것을 두고 오류 없이 넘어간다 */
    public void insert(String codeA, String codeB, int versionId, String report) {
        jdbc.sql("""
                INSERT INTO compare_report_cache (adm_code_a, adm_code_b, version_id, report)
                VALUES (:a, :b, :version, :report)
                ON CONFLICT (adm_code_a, adm_code_b, version_id) DO NOTHING
                """)
                .param("a", codeA)
                .param("b", codeB)
                .param("version", versionId)
                .param("report", report)
                .update();
    }

    /** 보관 기간(30일)이 지난 행을 지운다. 지운 행 수를 돌려준다 */
    public int deleteExpired() {
        return jdbc.sql("DELETE FROM compare_report_cache WHERE created_at < now() - make_interval(days => :days)")
                .param("days", RETENTION_DAYS)
                .update();
    }
}