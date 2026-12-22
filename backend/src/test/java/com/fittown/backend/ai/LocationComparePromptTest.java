package com.fittown.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.fittown.backend.ai.dto.LocationCategoryResult;
import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareInput.Better;
import com.fittown.backend.ai.dto.LocationCompareInput.Side;
import com.fittown.backend.ai.dto.Weights;
import java.util.List;
import org.junit.jupiter.api.Test;

class LocationComparePromptTest {

    @Test
    void 통계를_위치_1과_위치_2로_나눠_적는다() {
        Side a = new Side(List.of(new LocationCategoryResult("편의점", 4, 120, 90)), 12, 1, "중", 80);
        Side b = new Side(List.of(new LocationCategoryResult("공원", 0, null, 0)), 3, 0, "하", 55);

        String prompt = ClaudeAiService.locationComparePrompt(
                new LocationCompareInput(new Weights(3, 2, 2, 1, 2, 3), a, b, Better.A));

        assertThat(prompt)
                .contains("편의점 3", "안전 3")
                .contains("<location1>", "총점: 80/100", "편의점: 가장 가까운 곳 120m, 반경 500m 안 4곳, 점수 90")
                .contains("<location2>", "공원: 가장 가까운 곳 2km 이상")
                .contains("<result>총점은 위치 1이 더 높습니다</result>");
    }

    @Test
    void 안전에는_CCTV와_지구대_파출소_수가_함께_적힌다() {
        Side a = new Side(List.of(new LocationCategoryResult("편의점", 4, 120, 90)), 12, 1, "중", 80);
        Side b = new Side(List.of(new LocationCategoryResult("공원", 0, null, 0)), 3, 0, "하", 55);

        String prompt = ClaudeAiService.locationComparePrompt(
                new LocationCompareInput(new Weights(2, 2, 2, 2, 2, 2), a, b, Better.A));

        assertThat(prompt)
                .contains("CCTV 12대, 지구대·파출소 1곳, 안전 수준 중")
                .contains("CCTV 3대, 지구대·파출소 0곳, 안전 수준 하");
    }
}