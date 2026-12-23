package com.fittown.backend.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.AiUsageLimiter;
import com.fittown.backend.ai.dto.ChatIntent;
import com.fittown.backend.ai.dto.ChatIntent.District;
import com.fittown.backend.ai.dto.ChatIntent.Type;
import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.dto.DongCenter;
import com.fittown.backend.chat.dto.DongPlaces;
import com.fittown.backend.chat.service.ChatService;
import com.fittown.backend.chat.service.PlaceRecommendService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.region.service.RegionRecommendService;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatServiceTest {

    private final AiService ai = mock(AiService.class);
    private final PlaceRecommendService places = mock(PlaceRecommendService.class);
    private final RegionRecommendService regions = mock(RegionRecommendService.class);
    private final ChatService service = new ChatService(ai, new AiUsageLimiter(2), places, regions);

    @Test
    void 장소_질문은_조회한_숫자로_답한다() {
        when(ai.parseChatQuestion(any())).thenReturn(intent(Type.PLACE_RECOMMEND, "유치원"));
        when(places.recommend("30", "30200", "유치원")).thenReturn(List.of(
                new DongPlaces(new DongCenter("1", "유성구", "가동", 0, 0), 6, false, "해님유치원", 240),
                new DongPlaces(new DongCenter("2", "유성구", "나동", 0, 0), 0, false, "달님유치원", 1840)));

        ChatResponse response = service.answer(1, false, "유성구 유치원");

        assertEquals("유성구에서 '유치원' 기준으로 찾은 동네예요.", response.message());
        assertEquals("1km 안에 6곳, 가장 가까운 곳은 240m (해님유치원)", response.regions().get(0).reason());
        assertEquals("1km 안에는 없고, 가장 가까운 곳은 1.8km (달님유치원)", response.regions().get(1).reason());
    }

    @Test
    void 답할_수_없는_질문은_지어내지_않고_예시를_보여_준다() {
        when(ai.parseChatQuestion(any())).thenReturn(intent(Type.UNSUPPORTED, ""));

        ChatResponse response = service.answer(1, false, "집값 알려줘");

        assertTrue(response.message().contains("답하기 어려워요"));
        assertTrue(response.regions().isEmpty());
        verifyNoInteractions(places, regions);
    }

    @Test
    void 하루_횟수를_넘으면_AI를_부르지_않는다() {
        when(ai.parseChatQuestion(any())).thenReturn(intent(Type.UNSUPPORTED, ""));
        service.answer(1, false, "질문");
        service.answer(1, false, "질문");

        BusinessException e = assertThrows(BusinessException.class, () -> service.answer(1, false, "질문"));

        assertEquals(ErrorCode.TOO_MANY_REQUESTS, e.getErrorCode());
        verify(ai, times(2)).parseChatQuestion(any());
        service.answer(2, false, "질문");   // 다른 사람은 쓸 수 있다
    }

    @Test
    void 관리자는_횟수_제한이_없다() {
        when(ai.parseChatQuestion(any())).thenReturn(intent(Type.UNSUPPORTED, ""));

        for (int i = 0; i < 5; i++) {
            service.answer(1, true, "질문");
        }

        verify(ai, times(5)).parseChatQuestion(any());
    }

    private static ChatIntent intent(Type type, String place) {
        return new ChatIntent(type, place, District.YUSEONG_GU, "", "");
    }
}