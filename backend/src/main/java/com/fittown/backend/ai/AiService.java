package com.fittown.backend.ai;

import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.Weights;

public interface AiService {

    /** 지역 비교 리포트 (유채은 님의 지역 비교에서 호출) */
    String generateRegionCompareReport(RegionCompareInput input);

    /** 위치 비교 리포트 (김민서 님의 위치 비교에서 호출) */
    String generateLocationCompareReport(LocationCompareInput input);

    /** 자연어 조건 → 6개 항목 중요도. 예: "아이 키우기 좋은 조용한 동네" */
    Weights parseConditions(String text);
}