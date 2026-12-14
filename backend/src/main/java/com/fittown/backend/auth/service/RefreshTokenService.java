package com.fittown.backend.auth.service;

import com.fittown.backend.auth.entity.RefreshToken;
import com.fittown.backend.auth.repository.RefreshTokenRepository;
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
        byte[] bytes = new byte[32];            // 256비트 무작위 값
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(RefreshToken.create(userId, hash(raw), OffsetDateTime.now().plusDays(refreshTokenDays)));
        return raw;
    }

    public Duration lifetime() {
        return Duration.ofDays(refreshTokenDays);
    }

    public static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);   // 64자
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}