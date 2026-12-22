package com.fittown.backend.region.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.RegionCompareReport;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionCompareResponse.Grade;
import com.fittown.backend.region.dto.RegionCompareResponse.Item;
import com.fittown.backend.region.dto.RegionCompareResponse.Safety;
import com.fittown.backend.region.repository.CompareReportCacheRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

class RegionCompareReportServiceTest {

    private static final String SMALL = "3017051000"; // 코드가 작은 쪽 (캐시에서 a)
    private static final String LARGE = "3017052000";
    private static final Weights DEFAULT = RegionCompareCalculator.DEFAULT_WEIGHTS;
    private static final RegionCompareReport GENERATED = new RegionCompareReport("작은쪽", "큰쪽", "결론");

    private CompareReportCacheRepository cache;
    private AiService ai;
    private RegionCompareReportService service;

    @BeforeEach
    void setUp() {
        cache = mock(CompareReportCacheRepository.class);
        ai = mock(AiService.class);
        service = new RegionCompareReportService(cache, ai, JsonMapper.builder().build());
    }

    private static Item item(String code, String dong, int total) {
        return new Item(code, "대전", "서구", dong, total, List.of(),
                new Safety(Grade.MID, 40, 10, 5.0, 1));
    }

    @Test
    void 캐시가_없으면_AI를_부르고_저장한다() {
        when(cache.currentVersion()).thenReturn(Optional.of(1));
        when(cache.find(SMALL, LARGE, 1)).thenReturn(Optional.empty());
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);

        RegionCompareReport result = service.get(item(SMALL, "탄방동", 70), item(LARGE, "둔산동", 60), DEFAULT);

        assertEquals("작은쪽", result.summaryA());
        verify(cache).insert(anyString(), anyString(), anyInt(), anyString());
    }

    @Test
    void 캐시가_있으면_AI를_부르지_않는다() {
        when(cache.currentVersion()).thenReturn(Optional.of(1));
        when(cache.find(SMALL, LARGE, 1)).thenReturn(Optional.of(
                "{\"summaryA\":\"가\",\"summaryB\":\"나\",\"conclusion\":\"다\"}"));

        RegionCompareReport result = service.get(item(SMALL, "탄방동", 70), item(LARGE, "둔산동", 60), DEFAULT);

        assertEquals("가", result.summaryA());
        assertEquals("나", result.summaryB());
        verify(ai, never()).generateRegionCompareReport(any());
    }

    @Test
    void 순서가_반대로_들어오면_AI에는_정렬해서_보내고_설명은_맞바꿔_돌려준다() {
        when(cache.currentVersion()).thenReturn(Optional.of(1));
        when(cache.find(SMALL, LARGE, 1)).thenReturn(Optional.empty());
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);

        // 사용자는 큰 코드를 A로 골랐다
        RegionCompareReport result = service.get(item(LARGE, "둔산동", 60), item(SMALL, "탄방동", 70), DEFAULT);

        ArgumentCaptor<RegionCompareInput> captor = ArgumentCaptor.forClass(RegionCompareInput.class);
        verify(ai).generateRegionCompareReport(captor.capture());
        assertEquals("대전 서구 탄방동", captor.getValue().regionNameA()); // 작은 코드가 먼저
        assertEquals("작은쪽", result.summaryB()); // 사용자의 B(작은 코드)에 작은쪽 설명
        assertEquals("큰쪽", result.summaryA());
        assertEquals("결론", result.conclusion());
    }

    @Test
    void 데이터_버전이_없으면_캐시를_쓰지_않고_AI만_부른다() {
        when(cache.currentVersion()).thenReturn(Optional.empty());
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);

        service.get(item(SMALL, "탄방동", 70), item(LARGE, "둔산동", 60), DEFAULT);

        verify(cache, never()).find(anyString(), anyString(), anyInt());
        verify(cache, never()).insert(anyString(), anyString(), anyInt(), anyString());
    }

    @Test
    void 캐시_내용이_깨져_있으면_새로_만든다() {
        when(cache.currentVersion()).thenReturn(Optional.of(1));
        when(cache.find(SMALL, LARGE, 1)).thenReturn(Optional.of("not json"));
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);

        RegionCompareReport result = service.get(item(SMALL, "탄방동", 70), item(LARGE, "둔산동", 60), DEFAULT);

        assertEquals("작은쪽", result.summaryA());
        verify(ai).generateRegionCompareReport(any());
    }

    @Test
    void 기본이_아닌_중요도면_캐시를_쓰지_않고_중요도를_AI에_보낸다() {
        Weights custom = new Weights(3, 2, 2, 1, 2, 2);
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);

        service.get(item(SMALL, "탄방동", 70), item(LARGE, "둔산동", 60), custom);

        verify(cache, never()).currentVersion();
        verify(cache, never()).find(anyString(), anyString(), anyInt());
        verify(cache, never()).insert(anyString(), anyString(), anyInt(), anyString());
        ArgumentCaptor<RegionCompareInput> captor = ArgumentCaptor.forClass(RegionCompareInput.class);
        verify(ai).generateRegionCompareReport(captor.capture());
        assertEquals(custom, captor.getValue().weights());
    }

    @Test
    void 경찰_수와_안전_점수가_AI에_보내진다() {
        when(cache.currentVersion()).thenReturn(Optional.empty());
        when(ai.generateRegionCompareReport(any())).thenReturn(GENERATED);
        Item withPolice = new Item(SMALL, "대전", "서구", "탄방동", 70, List.of(),
                new Safety(Grade.HIGH, 65, 100, 80.0, 2));

        service.get(withPolice, item(LARGE, "둔산동", 60), DEFAULT);

        ArgumentCaptor<RegionCompareInput> captor = ArgumentCaptor.forClass(RegionCompareInput.class);
        verify(ai).generateRegionCompareReport(captor.capture());
        RegionCompareInput.Safety safety = captor.getValue().a().safety();   // 코드가 작은 SMALL 이 a
        assertEquals(2, safety.policeCount());
        assertEquals(65, safety.score());
        assertEquals("상", safety.grade());
    }
}