package com.fittown.backend.region.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.region.dto.SidoResponse;
import com.fittown.backend.region.dto.SigunguResponse;
import com.fittown.backend.region.repository.RegionCodeRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RegionService {

    private final RegionCodeRepository regionCodeRepository;

    public RegionService(RegionCodeRepository regionCodeRepository) {
        this.regionCodeRepository = regionCodeRepository;
    }

    public List<SidoResponse> getSidos() {
        return regionCodeRepository.findSidos();
    }

    public List<SigunguResponse> getSigungus(String sidoCode) {
        if (sidoCode == null || !sidoCode.matches("\\d{2}")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "시도 코드는 숫자 2자리여야 합니다");
        }
        return regionCodeRepository.findSigungus(sidoCode);
    }
}