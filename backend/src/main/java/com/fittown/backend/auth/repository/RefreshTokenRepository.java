package com.fittown.backend.auth.repository;

import com.fittown.backend.auth.entity.RefreshToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** 삭제된 행 수를 돌려준다. 0이면 이미 다른 요청이 사용(삭제)한 토큰이다. */
    @Modifying
    @Query("delete from RefreshToken t where t.tokenHash = :hash")
    int deleteByHash(@Param("hash") String hash);

    void deleteByUserId(Long userId);
}