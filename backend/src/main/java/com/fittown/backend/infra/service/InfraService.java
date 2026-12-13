// 지도 영역과 카테고리가 올바른지 검사, 맞으면 조회 코드 호출 

package com.fittown.backend.infra.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.infra.dto.FacilityResponse;
import com.fittown.backend.infra.repository.InfraFacilityQueryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class InfraService {

    static final int MAX_RESULTS = 2000;

    private final InfraFacilityQueryRepository repository;

    public InfraService(InfraFacilityQueryRepository repository) {
        this.repository = repository;
    }

    public List<FacilityResponse> findFacilities(List<String> categories,
                                                 double swLat, double swLng,
                                                 double neLat, double neLng) {
        List<String> codes = categories.stream()
                .map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
        if (codes.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "categories 는 하나 이상 필요합니다");
        }
        if (swLat < -90 || neLat > 90 || swLng < -180 || neLng > 180) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "좌표 범위가 올바르지 않습니다");
        }
        if (swLat >= neLat || swLng >= neLng) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "남서 좌표는 북동 좌표보다 작아야 합니다");
        }
        return repository.findInBounds(codes, swLat, swLng, neLat, neLng, MAX_RESULTS);
    }
}