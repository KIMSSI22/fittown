package com.fittown.backend.board.post.repository;

import com.fittown.backend.board.post.dto.PostListCondition;
import com.fittown.backend.board.post.dto.PostListItem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 게시글 목록 조회 */
@Repository
public class PostListRepository {

    private static final String SELECT_ITEM = """
            SELECT p.id, p.category, p.is_notice, p.title,
                   CASE WHEN u.deleted_at IS NULL THEN u.nickname ELSE '탈퇴한 사용자' END AS author_nickname,
                   (SELECT COUNT(*) FROM comments c
                     WHERE c.post_id = p.id AND c.deleted_at IS NULL) AS comment_count,
                   p.view_count, p.created_at,
                   s.name AS sido_name, g.name AS sigungu_name, r.dong_name
            FROM posts p
            JOIN users u ON u.id = p.user_id
            LEFT JOIN sidos s ON s.sido_code = p.sido_code
            LEFT JOIN sigungus g ON g.sigungu_code = p.sigungu_code
            LEFT JOIN regions r ON r.adm_code = p.adm_code
            """;

    private final JdbcClient jdbc;

    public PostListRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 공지 전체. 조건과 상관없이 항상 같은 목록이다 */
    public List<PostListItem> findNotices() {
        return jdbc.sql(SELECT_ITEM + """
                WHERE p.deleted_at IS NULL AND p.is_notice
                ORDER BY p.created_at DESC, p.id DESC
                """)
                .query(PostListRepository::mapItem)
                .list();
    }

    /** 조건에 맞는 일반 글(공지 제외)의 전체 개수 */
    public long count(PostListCondition condition) {
        Where where = where(condition);
        return jdbc.sql("SELECT COUNT(*) FROM posts p WHERE " + where.sql())
                .params(where.params())
                .query(Long.class)
                .single();
    }

    /** 조건에 맞는 일반 글(공지 제외)의 한 페이지. 최신순 */
    public List<PostListItem> find(PostListCondition condition, int limit, int offset) {
        Where where = where(condition);
        Map<String, Object> params = new HashMap<>(where.params());
        params.put("limit", limit);
        params.put("offset", offset);
        return jdbc.sql(SELECT_ITEM + " WHERE " + where.sql() + """
                 ORDER BY p.created_at DESC, p.id DESC
                 LIMIT :limit OFFSET :offset
                """)
                .params(params)
                .query(PostListRepository::mapItem)
                .list();
    }

    private record Where(String sql, Map<String, Object> params) {
    }

    private static Where where(PostListCondition c) {
        StringBuilder sql = new StringBuilder("p.deleted_at IS NULL AND NOT p.is_notice");
        Map<String, Object> params = new HashMap<>();

        if (c.category() != null) {
            sql.append(" AND p.category = :category");
            params.put("category", c.category().name());
        }
        if (c.admCode() != null) {
            sql.append(" AND p.adm_code = :admCode");
            params.put("admCode", c.admCode());
        }
        if (c.sigunguCode() != null) {
            sql.append(" AND p.sigungu_code = :sigunguCode");
            params.put("sigunguCode", c.sigunguCode());
        }
        if (c.sidoCode() != null) {
            sql.append(" AND p.sido_code = :sidoCode");
            params.put("sidoCode", c.sidoCode());
        }
        String pattern = c.likePattern();
        if (pattern != null) {
            params.put("pattern", pattern);
            switch (c.searchType()) {
                case TITLE -> sql.append(" AND p.title ILIKE :pattern");
                case CONTENT -> sql.append(" AND p.content ILIKE :pattern");
                case ALL -> sql.append(" AND (p.title ILIKE :pattern OR p.content ILIKE :pattern)");
            }
        }
        return new Where(sql.toString(), params);
    }

    private static PostListItem mapItem(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new PostListItem(
                rs.getLong("id"),
                rs.getString("category"),
                rs.getBoolean("is_notice"),
                rs.getString("title"),
                rs.getString("author_nickname"),
                rs.getInt("comment_count"),
                rs.getInt("view_count"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getString("sido_name"),
                rs.getString("sigungu_name"),
                rs.getString("dong_name"));
    }
}