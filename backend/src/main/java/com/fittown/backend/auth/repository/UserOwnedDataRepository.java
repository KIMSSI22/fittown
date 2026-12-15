package com.fittown.backend.auth.repository;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserOwnedDataRepository {

    // 회원 탈퇴 때 함께 삭제하는 테이블. 사용자 저장 데이터를 담는 테이블을 새로 만들면 여기에 추가한다.
    // (게시글, 댓글은 남기고 "탈퇴한 사용자"로 표시하므로 넣지 않는다)
    private static final List<String> TABLES =
            List.of("saved_locations", "saved_regions", "user_weights", "social_accounts");

    private final JdbcClient jdbc;

    public UserOwnedDataRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void deleteAllByUserId(long userId) {
        for (String table : TABLES) {   // 테이블 이름은 위 상수에서만 오므로 SQL 에 붙여도 안전하다
            jdbc.sql("DELETE FROM " + table + " WHERE user_id = :userId")
                    .param("userId", userId)
                    .update();
        }
    }
}