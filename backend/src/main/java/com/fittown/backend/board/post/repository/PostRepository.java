package com.fittown.backend.board.post.repository;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostRegion;
import java.sql.Types;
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
}