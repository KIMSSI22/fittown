package com.fittown.backend.auth.service;

import com.fittown.backend.auth.dto.SignupRequest;
import com.fittown.backend.auth.dto.SignupResponse;
import com.fittown.backend.auth.entity.User;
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

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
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
            // 위 검사를 통과한 뒤 같은 값이 동시에 들어온 경우 DB 제약이 막아 준다
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 아이디 또는 닉네임입니다");
        }
        return new SignupResponse(user.getId(), user.getLoginId(), user.getNickname());
    }
}