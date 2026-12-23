package com.fittown.backend.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fittown.backend.chat.dto.DongCenter;
import com.fittown.backend.chat.dto.DongPlaces;
import com.fittown.backend.chat.dto.DongPlaces.PlaceCount;
import com.fittown.backend.chat.kakao.KakaoLocalClient;
import com.fittown.backend.chat.kakao.KakaoPlace;
import com.fittown.backend.chat.kakao.PlaceQuery;
import com.fittown.backend.chat.repository.DongCenterRepository;
import com.fittown.backend.chat.service.PlaceRecommendService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlaceRecommendServiceTest {

    private final DongCenterRepository centers = mock(DongCenterRepository.class);
    private final KakaoLocalClient kakao = mock(KakaoLocalClient.class);
    private final PlaceRecommendService service = new PlaceRecommendService(centers, kakao);

    @BeforeEach
    void setUp() {
        // 위도(1~4)로 동을 구분한다
        when(centers.findCenters("30", null)).thenReturn(List.of(
                dong("가동", 1), dong("나동", 2), dong("다동", 3), dong("라동", 4)));
    }

    @Test
    void 가까이에_많은_동이_먼저_나오고_같으면_가까운_순이다() {
        places(1, new KakaoPlace("a", 900));
        places(2, new KakaoPlace("b", 300), new KakaoPlace("c", 800));
        places(3, new KakaoPlace("d", 100));
        places(4);   // 검색 결과 없음 → 순위에서 뺀다

        List<DongPlaces> result = service.recommend("30", null, List.of("유치원"));

        assertEquals(List.of("나동", "다동", "가동"), result.stream().map(p -> p.dong().dongName()).toList());
        assertEquals(2, result.get(0).places().get(0).countWithin1km());
        assertEquals("b", result.get(0).places().get(0).nearestName());
    }

    @Test
    void 주차장은_빼고_15곳이_모두_가까우면_더_있다고_알린다() {
        KakaoPlace[] full = new KakaoPlace[15];
        Arrays.setAll(full, i -> new KakaoPlace(i == 0 ? "마트 주차장" : "마트" + i, 100 + i));
        places(1, full);

        PlaceCount result = service.recommend("30", null, List.of("대형마트")).get(0).places().get(0);

        assertEquals(14, result.countWithin1km());
        assertEquals("마트1", result.nearestName());
        assertTrue(result.more());
    }

    @Test
    void 한_동이라도_검색에_실패하면_전체가_실패한다() {
        when(kakao.findNearest(any(), anyDouble(), anyDouble())).thenReturn(List.of(new KakaoPlace("a", 100)));
        when(kakao.findNearest(any(), eq(3.0), anyDouble()))
                .thenThrow(new BusinessException(ErrorCode.EXTERNAL_API_ERROR));

        assertThrows(BusinessException.class, () -> service.recommend("30", null, List.of("유치원")));
    }

    @Test
    void 종류_전체는_카테고리로_상호는_이름으로_찾는다() {
        assertEquals(new PlaceQuery(null, "MT1"), PlaceQuery.from("대형 마트"));
        assertEquals(new PlaceQuery("트레이더스", "MT1"), PlaceQuery.from("트레이더스"));
        assertEquals(new PlaceQuery("도서관", null), PlaceQuery.from("도서관"));
    }

    @Test
    void 여러_장소를_찾으면_모두_가까운_동이_먼저_나온다() {
        // 가동: 맥도날드만 많음, 나동: 둘 다 하나씩, 다동: 둘 다 멂, 라동: 버거킹이 아예 없음
        brands(1, List.of(new KakaoPlace("m", 100), new KakaoPlace("m", 200)), List.of(new KakaoPlace("b", 3000)));
        brands(2, List.of(new KakaoPlace("m", 900)), List.of(new KakaoPlace("b", 950)));
        brands(3, List.of(new KakaoPlace("m", 1500)), List.of(new KakaoPlace("b", 1600)));
        brands(4, List.of(new KakaoPlace("m", 100)), List.of());

        List<DongPlaces> result = service.recommend("30", null, List.of("맥도날드", "버거킹"));

        assertEquals(List.of("나동", "가동", "다동"), result.stream().map(p -> p.dong().dongName()).toList());
        assertTrue(result.get(0).hasAll());
    }

    private void brands(double lat, List<KakaoPlace> mcdonalds, List<KakaoPlace> burgerKing) {
        when(kakao.findNearest(eq(PlaceQuery.from("맥도날드")), eq(lat), anyDouble())).thenReturn(mcdonalds);
        when(kakao.findNearest(eq(PlaceQuery.from("버거킹")), eq(lat), anyDouble())).thenReturn(burgerKing);
    }

    private void places(double lat, KakaoPlace... places) {
        when(kakao.findNearest(any(), eq(lat), anyDouble())).thenReturn(List.of(places));
    }

    private static DongCenter dong(String name, double lat) {
        return new DongCenter("30000" + (int) lat, "유성구", name, lat, 127);
    }
}