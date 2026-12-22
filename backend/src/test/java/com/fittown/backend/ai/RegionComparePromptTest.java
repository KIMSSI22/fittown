package com.fittown.backend.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.RegionCompareInput.Better;
import com.fittown.backend.ai.dto.RegionCompareInput.Category;
import com.fittown.backend.ai.dto.RegionCompareInput.Safety;
import com.fittown.backend.ai.dto.RegionCompareInput.Side;
import com.fittown.backend.ai.dto.Weights;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegionComparePromptTest {

    private static final Weights WEIGHTS = new Weights(3, 2, 2, 1, 2, 2);

    private static Side side(int total, int cctvCount, String grade, int policeCount) {
        return new Side(
                List.of(new Category("편의점", 35, 22.0, 100)),
                new Safety(grade, cctvCount, 75.5, 100, policeCount),
                total);
    }

    private static RegionCompareInput input(Better better) {
        return new RegionCompareInput(WEIGHTS, "대전 서구 탄방동", side(77, 120, "상", 2),
                "대전 대덕구 대화동", side(16, 3, "하", 0), better);
    }

    @Test
    void 이름_점수_통계가_들어간다() {
        String prompt = ClaudeAiService.regionComparePrompt(input(Better.A));

        assertTrue(prompt.contains("<regionA>"));
        assertTrue(prompt.contains("이름: 대전 서구 탄방동"));
        assertTrue(prompt.contains("총점: 77/100"));
        assertTrue(prompt.contains("편의점: 35곳, 1km²당 22.0곳, 점수 100"));
        assertTrue(prompt.contains("안전: CCTV 3대"));
        assertTrue(prompt.contains("안전 수준 하"));
    }

    @Test
    void 경찰_수가_동_안_기준으로_들어간다() {
        String prompt = ClaudeAiService.regionComparePrompt(input(Better.A));

        assertTrue(prompt.contains("안전: CCTV 120대, 1km²당 75.5대, 동 안 지구대·파출소 2곳"));
        assertTrue(prompt.contains("안전: CCTV 3대, 1km²당 75.5대, 동 안 지구대·파출소 0곳"));
    }

    @Test
    void 중요도가_들어간다() {
        String prompt = ClaudeAiService.regionComparePrompt(input(Better.A));

        assertTrue(prompt.contains("편의점 3, 버스 정류장 2, 병원 2, 공원 1, 음식점 2, 안전 2"));
    }

    @Test
    void 결과_문장은_더_나은_쪽_이름으로_나온다() {
        assertTrue(ClaudeAiService.regionComparePrompt(input(Better.A))
                .contains("<result>총점은 대전 서구 탄방동이(가) 더 높습니다</result>"));
        assertTrue(ClaudeAiService.regionComparePrompt(input(Better.B))
                .contains("<result>총점은 대전 대덕구 대화동이(가) 더 높습니다</result>"));
        assertTrue(ClaudeAiService.regionComparePrompt(input(Better.TIE))
                .contains("<result>두 지역의 총점이 같습니다</result>"));
    }

    @Test
    void 프롬프트에_지역_번호_표현은_없다() {
        assertFalse(ClaudeAiService.regionComparePrompt(input(Better.A)).contains("지역 1"));
    }
}