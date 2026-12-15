package com.fittown.backend.auth.service;

import com.fittown.backend.auth.entity.RefreshToken;
import com.fittown.backend.auth.repository.RefreshTokenRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final long refreshTokenDays;

    public RefreshTokenService(RefreshTokenRepository repository,
                               @Value("${jwt.refresh-token-days}") long refreshTokenDays) {
        this.repository = repository;
        this.refreshTokenDays = refreshTokenDays;
    }

    /** 새 Refresh 토큰을 만들어 해시를 저장하고, 쿠키에 넣을 원문을 돌려준다. */
    @Transactional
    public String issue(Long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(RefreshToken.create(userId, hash(raw), OffsetDateTime.now().plusDays(refreshTokenDays)));
        return raw;
    }

    /** 유효한 토큰이면 한 번만 쓸 수 있게 삭제하고 회원 id를 돌려준다. 아니면 LOGIN_REQUIRED. */
    @Transactional
    public Long consume(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        String hash = hash(raw);
        RefreshToken token = repository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));
        if (token.isExpired()) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        if (repository.deleteByHash(hash) == 0) {   // 동시에 들어온 다른 요청이 먼저 사용함
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        return token.getUserId();
    }

    /** 로그아웃: 해당 토큰이 있으면 삭제한다. 없거나 이미 삭제됐어도 에러가 아니다. */
    @Transactional
    public void revoke(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        repository.deleteByHash(hash(raw));
    }

    /** 회원의 Refresh 토큰을 전부 폐기한다. (비밀번호 변경, 탈퇴) */
    @Transactional
    public void revokeAll(Long userId) {
        repository.deleteByUserId(userId);
    }

    public Duration lifetime() {
        return Duration.ofDays(refreshTokenDays);
    }

    public static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}