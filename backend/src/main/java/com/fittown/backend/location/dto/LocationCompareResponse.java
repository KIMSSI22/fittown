package com.fittown.backend.location.dto;

import com.fittown.backend.ai.dto.LocationCompareInput.Better;
import com.fittown.backend.ai.dto.LocationCompareReport;

/**
 * @param better 총점이 더 높은 쪽 A(위치 1), B(위치 2), 같으면 TIE
 * @param report AI 설명. 저장하지 않는다
 */
public record LocationCompareResponse(Item a, Item b, Better better, LocationCompareReport report) {

    /** @param alias 사용자가 붙인 이름. AI 에는 보내지 않고 화면에서만 쓴다 */
    public record Item(long id, String alias, LocationAnalyzeResponse analysis) {
    }
}