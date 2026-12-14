package com.fittown.backend.auth.repository;

import com.fittown.backend.auth.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    // login_id 는 탈퇴한 회원까지 포함해 전체에서 유일하므로 deleted_at 조건을 붙이지 않는다
    boolean existsByLoginId(String loginId);

    // 닉네임은 탈퇴하지 않은 회원끼리만 유일하다 (탈퇴한 회원의 닉네임은 재사용 가능)
    boolean existsByNicknameAndDeletedAtIsNull(String nickname);

    // 로그인은 탈퇴하지 않은 회원만
    Optional<User> findByLoginIdAndDeletedAtIsNull(String loginId);
}