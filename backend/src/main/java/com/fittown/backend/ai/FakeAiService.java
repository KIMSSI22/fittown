package com.fittown.backend.ai;

import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.Weights;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * llm.enabled가 true가 아니면(설정이 없을 때 포함) 이 가짜 구현 쓰기.
 */
@Service
@ConditionalOnProperty(name = "llm.enabled", havingValue = "false", matchIfMissing = true)
public class FakeAiService implements AiService {

    @Override
    public String generateRegionCompareReport(RegionCompareInput input) {
        return "[가짜 리포트] " + input.regionNameA() + "와 " + input.regionNameB()
                + "의 생활 인프라를 비교한 결과입니다.";
    }

    @Override
    public String generateLocationCompareReport(LocationCompareInput input) {
        return "[가짜 리포트] " + input.labelA() + "와 " + input.labelB()
                + "의 주변 시설을 비교한 결과입니다.";
    }

    @Override
    public Weights parseConditions(String text) {
        return new Weights(2, 2, 2, 2, 2, 2); // 전부 "중"
    }
}