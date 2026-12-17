package com.fittown.backend.ai;

import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareReport;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.ai.dto.RegionCompareReport;

public interface AiService {

    /** 지역 비교 리포트 */
    RegionCompareReport generateRegionCompareReport(RegionCompareInput input);

    /** 위치 비교 리포트 */
    LocationCompareReport generateLocationCompareReport(LocationCompareInput input);

    /** 자연어 조건 → 6개 항목 중요도. 예: "대학생이 자취하기 좋은 동네" */
    Weights parseConditions(String text);
}