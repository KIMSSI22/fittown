package com.fittown.backend.ai;

import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareReport;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.ai.dto.RegionCompareReport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import com.fittown.backend.ai.dto.ChatIntent;

import java.util.List;

/**
 * llm.enabled가 true가 아니면(설정이 없을 때 포함) 이 가짜 구현 쓰기.
 */
@Service
@ConditionalOnProperty(name = "llm.enabled", havingValue = "false", matchIfMissing = true)
public class FakeAiService implements AiService {

    @Override
    public RegionCompareReport generateRegionCompareReport(RegionCompareInput input) {
        String conclusion = switch (input.better()) {
            case A -> "[가짜 리포트] 총점은 " + input.regionNameA() + "이(가) 더 높습니다.";
            case B -> "[가짜 리포트] 총점은 " + input.regionNameB() + "이(가) 더 높습니다.";
            case TIE -> "[가짜 리포트] 두 지역의 총점이 같습니다.";
        };
        return new RegionCompareReport(
                "[가짜 리포트] " + input.regionNameA() + "의 총점은 " + input.a().totalScore() + "점입니다.",
                "[가짜 리포트] " + input.regionNameB() + "의 총점은 " + input.b().totalScore() + "점입니다.",
                conclusion);
    }

    @Override
    public LocationCompareReport generateLocationCompareReport(LocationCompareInput input) {
        String conclusion = switch (input.better()) {
            case A -> "[가짜 리포트] 총점은 위치 1이 더 높습니다.";
            case B -> "[가짜 리포트] 총점은 위치 2가 더 높습니다.";
            case TIE -> "[가짜 리포트] 두 위치의 총점이 같습니다.";
        };
        return new LocationCompareReport(
                "[가짜 리포트] 위치 1의 총점은 " + input.a().totalScore() + "점입니다.",
                "[가짜 리포트] 위치 2의 총점은 " + input.b().totalScore() + "점입니다.",
                conclusion);
    }

    @Override
    public Weights parseConditions(String text) {
        return new Weights(2, 2, 2, 2, 2, 2); // 전부 "중"
    }

    /** 무엇을 물어도 "유성구에서 유치원과 가까운 동네"로 해석한다 (화면 개발용) */
    @Override
    public ChatIntent parseChatQuestion(String question) {
        return new ChatIntent(ChatIntent.Type.PLACE_RECOMMEND, List.of("유치원"), ChatIntent.District.YUSEONG_GU, "", "");
    }
}