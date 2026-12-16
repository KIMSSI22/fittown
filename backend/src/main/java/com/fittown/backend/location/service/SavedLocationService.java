package com.fittown.backend.location.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.location.dto.SavedLocationRequest;
import com.fittown.backend.location.dto.SavedLocationResponse;
import com.fittown.backend.location.repository.LocationQueryRepository;
import com.fittown.backend.location.repository.LocationQueryRepository.RegionRow;
import com.fittown.backend.location.repository.SavedLocationRepository;
import com.fittown.backend.location.repository.SavedLocationRepository.Inserted;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavedLocationService {

    static final int MAX_COUNT = 10; // 한 사람이 저장할 수 있는 위치 수

    private final SavedLocationRepository savedLocationRepository;
    private final LocationQueryRepository locationQueryRepository;

    public SavedLocationService(SavedLocationRepository savedLocationRepository,
                                LocationQueryRepository locationQueryRepository) {
        this.savedLocationRepository = savedLocationRepository;
        this.locationQueryRepository = locationQueryRepository;
    }

    @Transactional
    public SavedLocationResponse save(long userId, SavedLocationRequest request) {
        String alias = request.alias().strip();
        if (alias.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "위치 이름을 입력해 주세요");
        }
        RegionRow region = locationQueryRepository.findRegion(request.lat(), request.lng())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "대전 안의 위치만 저장할 수 있습니다"));
        if (savedLocationRepository.countByUserId(userId) >= MAX_COUNT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "위치는 최대 " + MAX_COUNT + "개까지 저장할 수 있어요. 안 쓰는 위치를 지워 주세요");
        }
        if (savedLocationRepository.existsAlias(userId, alias)) {
            throw new BusinessException(ErrorCode.DUPLICATE, "같은 이름으로 저장한 위치가 있어요");
        }
        Inserted saved = savedLocationRepository.insert(userId, alias, request.lat(), request.lng());
        return new SavedLocationResponse(saved.id(), alias, request.lat(), request.lng(),
                region.dongName(), saved.createdAt());
    }

    public List<SavedLocationResponse> findAll(long userId) {
        return savedLocationRepository.findAllByUserId(userId);
    }

    public void delete(long userId, long id) {
        if (savedLocationRepository.delete(userId, id) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "저장된 위치를 찾을 수 없습니다");
        }
    }
}