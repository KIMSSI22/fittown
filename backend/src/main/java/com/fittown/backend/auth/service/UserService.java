package com.fittown.backend.auth.service;

import com.fittown.backend.auth.dto.MeResponse;
import com.fittown.backend.auth.entity.User;
import com.fittown.backend.auth.repository.UserRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(Long userId) {
        // 탈퇴한 회원은 Access 토큰이 남아 있어도(최대 30분) 거부한다
        User user = userRepository.findById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));
        return new MeResponse(user.getId(), user.getLoginId(), user.getNickname(), user.getEmail(),
                user.getRole().name(), user.getPasswordHash() != null);
    }
}