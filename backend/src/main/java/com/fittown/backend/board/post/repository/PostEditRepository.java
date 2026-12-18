package com.fittown.backend.board.post.repository;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostOwner;
import com.fittown.backend.board.post.dto.PostRegion;
import java.sql.Types;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 게시글 수정과 삭제 */
@Repository
public class PostEditRepository {

    private final JdbcClient jdbc;

    public PostEditRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 삭제되지 않은 글의 작성자와 공지 여부. 없거나 삭제됐으면 비어 있다 */
    public Optional<PostOwner> findOwner(long id) {
        return jdbc.sql("SELECT user_id, is_notice FROM posts WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .query((rs, rowNum) -> new PostOwner(rs.getLong("user_id"), rs.getBoolean("is_notice")))
                .optional();
    }

    /** 글을 수정한다. 수정할 글이 없으면 false */
    public boolean update(long id, PostCategory category, PostRegion region,
                          String title, String content, boolean notice) {
        return jdbc.sql("""
                UPDATE posts
                SET category = :category, sido_code = :sidoCode, sigungu_code = :sigunguCode,
                    adm_code = :admCode, title = :title, content = :content,
                    is_notice = :notice, updated_at = now()
                WHERE id = :id AND deleted_at IS NULL
                """)
                .param("id", id)
                .param("category", category.name())
                .param("sidoCode", region.sidoCode(), Types.VARCHAR)
                .param("sigunguCode", region.sigunguCode(), Types.VARCHAR)
                .param("admCode", region.admCode(), Types.VARCHAR)
                .param("title", title)
                .param("content", content)
                .param("notice", notice)
                .update() > 0;
    }

    /** 글을 삭제 처리한다(deleted_at). 삭제할 글이 없으면 false */
    public boolean softDelete(long id) {
        return jdbc.sql("UPDATE posts SET deleted_at = now() WHERE id = :id AND deleted_at IS NULL")
                .param("id", id)
                .update() > 0;
    }
}