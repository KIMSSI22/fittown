package com.fittown.backend.ai;

import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareReport;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.ai.dto.RegionCompareReport;
import com.fittown.backend.ai.dto.ChatIntent;

public interface AiService {

    /** 지역 비교 리포트 */
    RegionCompareReport generateRegionCompareReport(RegionCompareInput input);

    /** 위치 비교 리포트 */
    LocationCompareReport generateLocationCompareReport(LocationCompareInput input);

    /** 자연어 조건 → 6개 항목 중요도. 예: "대학생이 자취하기 좋은 동네" */
    Weights parseConditions(String text);
    
    /** 챗봇 질문 → 질문 종류와 찾을 장소, 지역 */
    ChatIntent parseChatQuestion(String question);
}