package com.fittown.backend.board.post.repository;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostDetailRow;
import com.fittown.backend.board.post.dto.PostRegion;
import java.sql.Types;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PostRepository {

    private final JdbcClient jdbc;

    public PostRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 게시글을 저장하고 새 id를 돌려준다 */
    public long insert(long userId, PostCategory category, PostRegion region,
                       String title, String content, boolean notice) {
        return jdbc.sql("""
                INSERT INTO posts (user_id, category, sido_code, sigungu_code, adm_code,
                                   title, content, is_notice)
                VALUES (:userId, :category, :sidoCode, :sigunguCode, :admCode,
                        :title, :content, :notice)
                RETURNING id
                """)
                .param("userId", userId)
                .param("category", category.name())
                .param("sidoCode", region.sidoCode(), Types.VARCHAR)
                .param("sigunguCode", region.sigunguCode(), Types.VARCHAR)
                .param("admCode", region.admCode(), Types.VARCHAR)
                .param("title", title)
                .param("content", content)
                .param("notice", notice)
                .query(Long.class)
                .single();
    }

    /** 삭제되지 않은 글의 조회수를 1 올린다. 글이 없거나 삭제됐으면 false */
    public boolean increaseViewCount(long id) {
        return jdbc.sql("UPDATE posts SET view_count = view_count + 1 WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .update() > 0;
    }

    /** 상세 조회. 삭제된 글은 비어 있다 */
    public Optional<PostDetailRow> findDetail(long id) {
        return jdbc.sql("""
                SELECT p.id, p.category, p.is_notice, p.title, p.content,
                       p.sido_code, p.sigungu_code, p.adm_code,
                       s.name AS sido_name, g.name AS sigungu_name, r.dong_name,
                       p.user_id,
                       CASE WHEN u.deleted_at IS NULL THEN u.nickname ELSE '탈퇴한 사용자' END AS author_nickname,
                       p.view_count,
                       (SELECT COUNT(*) FROM comments c
                         WHERE c.post_id = p.id AND c.deleted_at IS NULL) AS comment_count,
                       p.created_at,
                       CASE WHEN p.updated_at > p.created_at THEN p.updated_at END AS updated_at
                FROM posts p
                JOIN users u ON u.id = p.user_id
                LEFT JOIN sidos s ON s.sido_code = p.sido_code
                LEFT JOIN sigungus g ON g.sigungu_code = p.sigungu_code
                LEFT JOIN regions r ON r.adm_code = p.adm_code
                WHERE p.id = :id AND p.deleted_at IS NULL
                """)
                .param("id", id)
                .query((rs, rowNum) -> new PostDetailRow(
                        rs.getLong("id"),
                        rs.getString("category"),
                        rs.getBoolean("is_notice"),
                        rs.getString("title"),
                        rs.getString("content"),
                        rs.getString("sido_code"),
                        rs.getString("sigungu_code"),
                        rs.getString("adm_code"),
                        rs.getString("sido_name"),
                        rs.getString("sigungu_name"),
                        rs.getString("dong_name"),
                        rs.getLong("user_id"),
                        rs.getString("author_nickname"),
                        rs.getInt("view_count"),
                        rs.getInt("comment_count"),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        rs.getTimestamp("updated_at") == null
                                ? null : rs.getTimestamp("updated_at").toLocalDateTime()))
                .optional();
    }
}