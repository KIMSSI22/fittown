package com.fittown.backend.auth.service;

import com.fittown.backend.auth.dto.LoginRequest;
import com.fittown.backend.auth.dto.LoginResponse;
import com.fittown.backend.auth.dto.SignupRequest;
import com.fittown.backend.auth.dto.SignupResponse;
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
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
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

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        User user = userRepository.findByLoginIdAndDeletedAtIsNull(req.loginId()).orElse(null);

        // 아이디가 없어도 해시 비교를 한 번 수행해서, 응답 시간 차이로 아이디 존재 여부를 알 수 없게 한다
        boolean hasPassword = user != null && user.getPasswordHash() != null;
        boolean matches = passwordEncoder.matches(req.password(), hasPassword ? user.getPasswordHash() : dummyHash);

        // 아이디 없음, 비밀번호 틀림, 탈퇴한 계정 모두 같은 응답
        if (!hasPassword || !matches) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return new LoginResponse(jwtTokenProvider.createAccessToken(user), "Bearer",
                jwtTokenProvider.accessTokenSeconds());
    }
}