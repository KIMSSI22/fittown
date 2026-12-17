package com.fittown.backend.region.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.region.dto.SavedRegionResponse;
import com.fittown.backend.region.repository.SavedRegionRepository;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class SavedRegionService {

    public static final int MAX_SAVED = 10;

    private final SavedRegionRepository repository;

    public SavedRegionService(SavedRegionRepository repository) {
        this.repository = repository;
    }

    public List<SavedRegionResponse> list(long userId) {
        return repository.findAll(userId);
    }

    public void add(long userId, String admCode) {
        validate(admCode);
        if (!repository.regionExists(admCode)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 지역이에요");
        }
        if (repository.exists(userId, admCode)) {
            throw duplicate();
        }
        if (repository.count(userId) >= MAX_SAVED) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "저장은 최대 " + MAX_SAVED + "개까지 할 수 있어요");
        }
        try {
            repository.insert(userId, admCode);
        } catch (DuplicateKeyException e) {
            // 동시에 두 번 눌러서 위의 확인을 둘 다 통과한 경우. DB 제약이 마지막으로 막는다
            throw duplicate();
        }
    }

    /** 저장돼 있지 않아도 오류로 보지 않는다 (더블클릭에도 안전) */
    public void remove(long userId, String admCode) {
        validate(admCode);
        repository.delete(userId, admCode);
    }

    private void validate(String admCode) {
        if (admCode == null || !admCode.matches("\\d{10}")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "행정동 코드는 숫자 10자리여야 합니다");
        }
    }

    private BusinessException duplicate() {
        return new BusinessException(ErrorCode.DUPLICATE, "이미 저장한 지역이에요");
    }
}