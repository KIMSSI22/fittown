package com.fittown.backend.auth.service;

import com.fittown.backend.auth.dto.LoginRequest;
import com.fittown.backend.auth.dto.LoginResponse;
import com.fittown.backend.auth.dto.LoginResult;
import com.fittown.backend.auth.dto.SignupRequest;
import com.fittown.backend.auth.dto.SignupResponse;
import com.fittown.backend.auth.dto.AvailabilityResponse;
import com.fittown.backend.auth.validation.AuthRules;
import com.fittown.backend.auth.entity.User;
import com.fittown.backend.auth.jwt.JwtTokenProvider;
import com.fittown.backend.auth.repository.UserRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional
    public SignupResponse signup(SignupRequest req) {
        if (userRepository.existsByLoginId(req.loginId())) {
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 아이디입니다");
        }
        if (userRepository.existsByNicknameAndDeletedAtIsNull(req.nickname())) {
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 닉네임입니다");
        }

        String email = (req.email() == null || req.email().isBlank()) ? null : req.email().trim();
        User user = User.createLocal(req.loginId(), passwordEncoder.encode(req.password()), email, req.nickname());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 아이디 또는 닉네임입니다");
        }
        return new SignupResponse(user.getId(), user.getLoginId(), user.getNickname());
    }

    // 가입 전 중복 확인. 실제 가입 때도 signup() 이 다시 검사한다 (확인과 가입 사이에 다른 사람이 먼저 가입할 수 있음)
    @Transactional(readOnly = true)
    public AvailabilityResponse checkLoginId(String loginId) {
        if (!AuthRules.isValidLoginId(loginId)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, AuthRules.LOGIN_ID_MESSAGE);
        }
        return new AvailabilityResponse(!userRepository.existsByLoginId(loginId));
    }

    @Transactional(readOnly = true)
    public AvailabilityResponse checkNickname(String nickname) {
        if (!AuthRules.isValidNickname(nickname)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "닉네임은 2~20자로 입력해 주세요");
        }
        return new AvailabilityResponse(!userRepository.existsByNicknameAndDeletedAtIsNull(nickname.strip()));
    }

    @Transactional   // Refresh 토큰을 저장하므로 readOnly 가 아니다
    public LoginResult login(LoginRequest req) {
        User user = userRepository.findByLoginIdAndDeletedAtIsNull(req.loginId()).orElse(null);

        boolean hasPassword = user != null && user.getPasswordHash() != null;
        boolean matches = passwordEncoder.matches(req.password(), hasPassword ? user.getPasswordHash() : dummyHash);

        if (!hasPassword || !matches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        LoginResponse body = new LoginResponse(jwtTokenProvider.createAccessToken(user), "Bearer",
                jwtTokenProvider.accessTokenSeconds());
        return new LoginResult(body, refreshTokenService.issue(user.getId()));
    }

    @Transactional
    public LoginResult refresh(String rawRefreshToken) {
        Long userId = refreshTokenService.consume(rawRefreshToken);
        User user = userRepository.findById(userId)
                .filter(u -> u.getDeletedAt() == null)           // 탈퇴한 회원은 갱신 불가
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));

        LoginResponse body = new LoginResponse(jwtTokenProvider.createAccessToken(user), "Bearer",
                jwtTokenProvider.accessTokenSeconds());
        return new LoginResult(body, refreshTokenService.issue(userId));
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }
}