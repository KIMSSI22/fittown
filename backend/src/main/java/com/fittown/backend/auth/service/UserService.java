package com.fittown.backend.auth.service;

import com.fittown.backend.auth.dto.MeResponse;
import com.fittown.backend.auth.dto.UpdateMeRequest;
import com.fittown.backend.auth.dto.UpdateMeResult;
import com.fittown.backend.auth.entity.User;
import com.fittown.backend.auth.repository.UserRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.auth.dto.WithdrawRequest;
import com.fittown.backend.auth.repository.UserOwnedDataRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final UserOwnedDataRepository ownedDataRepository;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       RefreshTokenService refreshTokenService, UserOwnedDataRepository ownedDataRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.ownedDataRepository = ownedDataRepository;
    }

    @Transactional(readOnly = true)
    public MeResponse getMe(Long userId) {
        return toMe(findActive(userId));
    }

    @Transactional
    public UpdateMeResult update(Long userId, UpdateMeRequest req) {
        User user = findActive(userId);

        // TODO: 소셜 전용 계정(비밀번호 없음)의 수정 정책은 소셜 로그인 브랜치에서 정한다
        if (user.getPasswordHash() == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "소셜 로그인 계정은 아직 회원정보를 수정할 수 없습니다");
        }
        // 현재 비밀번호가 틀리면 어떤 항목도 수정하지 않는다
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "현재 비밀번호가 올바르지 않습니다");
        }

        String nickname = req.nickname().trim();
        if (!nickname.equals(user.getNickname()) && userRepository.existsByNicknameAndDeletedAtIsNull(nickname)) {
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 닉네임입니다");
        }
        String email = (req.email() == null || req.email().isBlank()) ? null : req.email().trim();
        boolean changePassword = req.newPassword() != null && !req.newPassword().isBlank();

        user.updateProfile(nickname, email);
        if (changePassword) {
            user.changePasswordHash(passwordEncoder.encode(req.newPassword()));
        }
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // 위 검사를 통과한 뒤 같은 닉네임이 동시에 들어온 경우 DB 제약이 막아 준다
            throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 닉네임입니다");
        }

        // 비밀번호를 바꿨으면 모든 기기의 Refresh 토큰을 폐기하고, 현재 기기에는 새 토큰을 발급한다
        String newRefreshToken = null;
        if (changePassword) {
            refreshTokenService.revokeAll(userId);
            newRefreshToken = refreshTokenService.issue(userId);
        }
        return new UpdateMeResult(toMe(user), newRefreshToken);
    }

    @Transactional
    public void withdraw(Long userId, WithdrawRequest req) {
        User user = findActive(userId);

        // TODO: 소셜 전용 계정(비밀번호 없음)의 탈퇴 정책은 소셜 로그인 브랜치에서 정한다
        if (user.getPasswordHash() == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "소셜 로그인 계정은 아직 탈퇴할 수 없습니다");
        }
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "현재 비밀번호가 올바르지 않습니다");
        }

        // 아래 세 단계는 한 트랜잭션이라 하나라도 실패하면 모두 되돌려진다
        ownedDataRepository.deleteAllByUserId(userId);
        refreshTokenService.revokeAll(userId);
        user.withdraw();
        userRepository.save(user);
    }

    private User findActive(Long userId) {
        // 탈퇴한 회원은 Access 토큰이 남아 있어도(최대 30분) 거부한다
        return userRepository.findById(userId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));
    }

    private MeResponse toMe(User user) {
        return new MeResponse(user.getId(), user.getLoginId(), user.getNickname(), user.getEmail(),
                user.getRole().name(), user.getPasswordHash() != null);
    }
}