// 저장된 위치 (saved_locations). 모든 조회와 삭제에 user_id 조건을 붙여 남의 위치는 보이지 않게 한다

package com.fittown.backend.location.repository;

import com.fittown.backend.location.dto.SavedLocationResponse;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SavedLocationRepository {

    // 동 이름은 저장하지 않고 조회할 때 경계(regions)로 계산한다
    private static final String SELECT_SQL = """
            SELECT s.id, s.alias, ST_Y(s.location) AS lat, ST_X(s.location) AS lng,
                   r.dong_name, s.created_at
            FROM saved_locations s
            LEFT JOIN LATERAL (
                SELECT dong_name FROM regions
                WHERE is_active AND ST_Contains(boundary, s.location)
                LIMIT 1
            ) r ON true
            """;

    private final JdbcClient jdbc;

    public SavedLocationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public int countByUserId(long userId) {
        return jdbc.sql("SELECT count(*) FROM saved_locations WHERE user_id = :userId")
                .param("userId", userId)
                .query(Integer.class)
                .single();
    }

    public boolean existsAlias(long userId, String alias) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM saved_locations WHERE user_id = :userId AND alias = :alias)")
                .param("userId", userId).param("alias", alias)
                .query(Boolean.class)
                .single();
    }

    /** 저장하고 새 id 와 저장 시각을 돌려준다 */
    public Inserted insert(long userId, String alias, double lat, double lng) {
        return jdbc.sql("""
                        INSERT INTO saved_locations (user_id, alias, location)
                        VALUES (:userId, :alias, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326))
                        RETURNING id, created_at
                        """)
                .param("userId", userId).param("alias", alias)
                .param("lat", lat).param("lng", lng)
                .query((rs, n) -> new Inserted(rs.getLong("id"), rs.getObject("created_at", OffsetDateTime.class)))
                .single();
    }

    public record Inserted(long id, OffsetDateTime createdAt) {
    }

    /** 최근에 저장한 것부터 */
    public List<SavedLocationResponse> findAllByUserId(long userId) {
        return jdbc.sql(SELECT_SQL + " WHERE s.user_id = :userId ORDER BY s.created_at DESC, s.id DESC")
                .param("userId", userId)
                .query((rs, n) -> new SavedLocationResponse(
                        rs.getLong("id"),
                        rs.getString("alias"),
                        rs.getDouble("lat"),
                        rs.getDouble("lng"),
                        rs.getString("dong_name"),
                        rs.getObject("created_at", OffsetDateTime.class)))
                .list();
    }

    /** 지운 행 수 (0이면 없거나 남의 위치) */
    public int delete(long userId, long id) {
        return jdbc.sql("DELETE FROM saved_locations WHERE user_id = :userId AND id = :id")
                .param("userId", userId).param("id", id)
                .update();
    }
}