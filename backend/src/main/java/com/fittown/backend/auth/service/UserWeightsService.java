package com.fittown.backend.auth.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.auth.repository.UserWeightsRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UserWeightsService {

    private final UserWeightsRepository repository;

    public UserWeightsService(UserWeightsRepository repository) {
        this.repository = repository;
    }

    /** 저장한 가중치. 저장한 적이 없으면 비어 있다 */
    public Optional<Weights> get(long userId) {
        return repository.find(userId);
    }

    /** 저장(덮어쓰기). 각 항목은 1(하), 2(중), 3(상) 중 하나여야 한다 */
    public void save(long userId, Weights weights) {
        if (!valid(weights)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "인프라 중요도는 1(하), 2(중), 3(상) 중 하나여야 해요");
        }
        repository.save(userId, weights);
    }

    private static boolean valid(Weights w) {
        return inRange(w.convenience()) && inRange(w.busStop()) && inRange(w.hospital())
                && inRange(w.park()) && inRange(w.restaurant()) && inRange(w.safety());
    }

    private static boolean inRange(int value) {
        return value >= 1 && value <= 3;
    }
}