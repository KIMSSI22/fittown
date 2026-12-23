package com.fittown.backend.chat.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.kakao.DriveResult;
import com.fittown.backend.chat.kakao.KakaoLocalClient;
import com.fittown.backend.chat.kakao.KakaoNaviClient;
import com.fittown.backend.chat.kakao.KakaoPoint;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TrafficServiceTest {

    private final KakaoLocalClient local = mock(KakaoLocalClient.class);
    private final KakaoNaviClient navi = mock(KakaoNaviClient.class);
    private final TrafficService service = new TrafficService(local, navi);

    @Test
    void 시간대별_시간과_막히는_정도를_답한다() {
        found("대전역", "충남대");
        when(navi.drive(any(), any(), isNull())).thenReturn(minutes(32));
        departAt(8, 41);
        departAt(14, 30);
        departAt(18, 65);
        departAt(4, 22);

        ChatResponse response = service.answer("대전역", "충남대");

        assertEquals("""
                대전역 → 충남대, 자동차로 약 12.3km예요.
                퇴근 시간에 많이 막히는 편이에요.
                · 지금: 32분
                · 출근 시간(오전 8시): 41분
                · 낮(오후 2시): 30분
                · 퇴근 시간(오후 6시 30분): 1시간 5분
                · 안 막힐 때(새벽 4시): 22분""", response.message());
    }

    @Test
    void 위치를_못_찾으면_길찾기를_부르지_않는다() {
        found("대전역");
        when(local.findPoint("없는곳")).thenReturn(Optional.empty());

        assertTrue(service.answer("대전역", "없는곳").message().startsWith("'없는곳' 위치를"));
        verifyNoInteractions(navi);
    }

    @Test
    void 길이_없으면_없다고_답한다() {
        found("대전역", "대전역 광장");
        when(navi.drive(any(), any(), any())).thenReturn(Optional.empty());

        assertTrue(service.answer("대전역", "대전역 광장").message().startsWith("두 곳 사이의 자동차 길을 찾지 못했어요"));
    }

    @Test
    void 막히는_정도는_새벽과_비교한다() {
        assertEquals("출근 시간에 많이 막히는 편이에요.", TrafficService.verdict(1500, 1400, 1000));
        assertEquals("퇴근 시간에 조금 막히는 편이에요.", TrafficService.verdict(1100, 1200, 1000));
        assertEquals("출퇴근 시간에도 크게 막히지 않는 편이에요.", TrafficService.verdict(1100, 1190, 1000));
    }

    @Test
    void 예상_날짜는_다음_화수목이다() {
        assertEquals(LocalDate.of(2026, 12, 24), TrafficService.nextWeekday(LocalDate.of(2026, 12, 23)));   // 수 → 목
        assertEquals(LocalDate.of(2026, 12, 29), TrafficService.nextWeekday(LocalDate.of(2026, 12, 24)));   // 목 → 다음 주 화
    }

    private void found(String... names) {
        for (String name : names) {
            when(local.findPoint(name)).thenReturn(Optional.of(new KakaoPoint(name, 36.3, 127.4)));
        }
    }

    private void departAt(int hour, int minutes) {
        when(navi.drive(any(), any(), argThat(time -> time != null && time.getHour() == hour))).thenReturn(minutes(minutes));
    }

    private static Optional<DriveResult> minutes(int minutes) {
        return Optional.of(new DriveResult(minutes * 60, 12_300));
    }
}