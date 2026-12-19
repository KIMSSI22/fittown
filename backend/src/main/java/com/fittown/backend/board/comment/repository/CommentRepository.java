package com.fittown.backend.board.comment.repository;

import com.fittown.backend.board.comment.dto.CommentInfo;
import com.fittown.backend.board.comment.dto.CommentRow;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CommentRepository {

    // 목록에 보이는 최상위 댓글: 삭제되지 않았거나, 삭제됐어도 살아 있는 대댓글이 남은 것
    private static final String VISIBLE_TOP_LEVEL = """
            c.post_id = :postId AND c.parent_id IS NULL
              AND (c.deleted_at IS NULL
                   OR EXISTS (SELECT 1 FROM comments r
                              WHERE r.parent_id = c.id AND r.deleted_at IS NULL))
            """;

    private static final String SELECT_ROW = """
            SELECT c.id, c.parent_id, c.user_id,
                   CASE WHEN u.deleted_at IS NULL THEN u.nickname ELSE '탈퇴한 사용자' END AS nickname,
                   (c.user_id = p.user_id) AS post_author,
                   c.content,
                   (c.deleted_at IS NOT NULL) AS deleted,
                   c.created_at
            FROM comments c
            JOIN users u ON u.id = c.user_id
            JOIN posts p ON p.id = c.post_id
            """;

    private final JdbcClient jdbc;

    public CommentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 글이 있고 삭제되지 않았는지 */
    public boolean postExists(long postId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM posts WHERE id = :postId AND deleted_at IS NULL)")
                .param("postId", postId)
                .query(Boolean.class)
                .single();
    }

    /** 삭제되지 않은 댓글과 대댓글의 합 */
    public long countAlive(long postId) {
        return jdbc.sql("SELECT COUNT(*) FROM comments WHERE post_id = :postId AND deleted_at IS NULL")
                .param("postId", postId)
                .query(Long.class)
                .single();
    }

    /** 목록에 보이는 최상위 댓글 수 (삭제 자리표시 포함) */
    public long countVisibleTopLevel(long postId) {
        return jdbc.sql("SELECT COUNT(*) FROM comments c WHERE " + VISIBLE_TOP_LEVEL)
                .param("postId", postId)
                .query(Long.class)
                .single();
    }

    /** 목록에 보이는 최상위 댓글을 오래된 순으로 한 페이지 */
    public List<CommentRow> findTopLevel(long postId, int limit, int offset) {
        return jdbc.sql(SELECT_ROW + "WHERE " + VISIBLE_TOP_LEVEL
                        + "ORDER BY c.created_at, c.id LIMIT :limit OFFSET :offset")
                .param("postId", postId)
                .param("limit", limit)
                .param("offset", offset)
                .query(CommentRepository::mapRow)
                .list();
    }

    /** 부모 댓글들의 삭제되지 않은 대댓글 (오래된 순) */
    public List<CommentRow> findReplies(List<Long> parentIds) {
        if (parentIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(SELECT_ROW + """
                        WHERE c.parent_id IN (:parentIds) AND c.deleted_at IS NULL
                        ORDER BY c.created_at, c.id
                        """)
                .param("parentIds", parentIds)
                .query(CommentRepository::mapRow)
                .list();
    }

    /** 댓글 정보. 없거나 글이 삭제됐으면 비어 있다 (댓글 자체가 삭제된 경우는 deleted=true 로 돌려준다) */
    public Optional<CommentInfo> findInfo(long id) {
        return jdbc.sql("""
                        SELECT c.id, c.post_id, c.parent_id, c.user_id, (c.deleted_at IS NOT NULL) AS deleted
                        FROM comments c
                        JOIN posts p ON p.id = c.post_id
                        WHERE c.id = :id AND p.deleted_at IS NULL
                        """)
                .param("id", id)
                .query((rs, rowNum) -> new CommentInfo(
                        rs.getLong("id"),
                        rs.getLong("post_id"),
                        rs.getObject("parent_id", Long.class),
                        rs.getLong("user_id"),
                        rs.getBoolean("deleted")))
                .optional();
    }

    /** 댓글을 저장하고 새 id를 돌려준다 */
    public long insert(long postId, long userId, Long parentId, String content) {
        return jdbc.sql("""
                        INSERT INTO comments (post_id, user_id, parent_id, content)
                        VALUES (:postId, :userId, :parentId, :content)
                        RETURNING id
                        """)
                .param("postId", postId)
                .param("userId", userId)
                .param("parentId", parentId, Types.BIGINT)
                .param("content", content)
                .query(Long.class)
                .single();
    }

    /** 내용 수정. updated_at 은 자동으로 바뀌지 않아서 직접 now() 로 바꾼다 */
    public void updateContent(long id, String content) {
        jdbc.sql("UPDATE comments SET content = :content, updated_at = now() WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .param("content", content)
                .update();
    }

    /** 소프트 삭제. 이미 삭제된 댓글은 그대로 둔다 (처음 삭제한 시각 유지) */
    public void softDelete(long id) {
        jdbc.sql("UPDATE comments SET deleted_at = now() WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .update();
    }

    private static CommentRow mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new CommentRow(
                rs.getLong("id"),
                rs.getObject("parent_id", Long.class),
                rs.getLong("user_id"),
                rs.getString("nickname"),
                rs.getBoolean("post_author"),
                rs.getString("content"),
                rs.getBoolean("deleted"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }
}