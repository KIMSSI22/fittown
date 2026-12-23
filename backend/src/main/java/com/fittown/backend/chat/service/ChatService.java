package com.fittown.backend.chat.service;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.AiUsageLimiter;
import com.fittown.backend.ai.dto.ChatIntent;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.dto.DongPlaces;
import com.fittown.backend.chat.dto.DongPlaces.PlaceCount;
import com.fittown.backend.region.dto.ScoredRegion;
import com.fittown.backend.region.service.RegionRecommendService;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 챗봇. AI는 질문을 해석만 하고, 답은 조회한 숫자를 정해진 문장에 넣어 만든다.
 * 카카오 검색 결과는 AI에 보내지 않는다.
 */
@Service
public class ChatService {

    private static final int MAX_PLACES = 3;   // 장소마다 동네 수만큼 카카오를 부르므로 3개까지만

    private static final String DAEJEON = "30";
    private static final String EXAMPLES = """
            이렇게 물어보세요.
            · 유성구에서 유치원 가까운 동네 추천해줘
            · 대전에서 대형마트랑 가까운 동네 알려줘
            · 중구에서 공원 많고 안전한 동네 추천해줘
            · 대전역에서 충남대까지 많이 막혀?""";

    private final AiService aiService;
    private final AiUsageLimiter usageLimiter;
    private final PlaceRecommendService placeRecommendService;
    private final RegionRecommendService regionRecommendService;

    private final TrafficService trafficService;

    public ChatService(AiService aiService, AiUsageLimiter usageLimiter,
                       PlaceRecommendService placeRecommendService, RegionRecommendService regionRecommendService,
                       TrafficService trafficService) {
        this.aiService = aiService;
        this.usageLimiter = usageLimiter;
        this.placeRecommendService = placeRecommendService;
        this.regionRecommendService = regionRecommendService;
        this.trafficService = trafficService;
    }

    public ChatResponse answer(long userId, boolean admin, String question) {
        usageLimiter.use(userId, admin);
        ChatIntent intent = aiService.parseChatQuestion(question);
        return switch (intent.type()) {
            case PLACE_RECOMMEND -> recommendByPlace(intent);
            case INFRA_RECOMMEND -> recommendByInfra(intent, question);
            case TRAFFIC -> answerTraffic(intent);
            case UNSUPPORTED -> ChatResponse.text("그 질문에는 정확한 데이터가 없어서 답하기 어려워요.\n" + EXAMPLES);
        };
    }

    /** 두 곳 사이의 자동차 이동 시간 → 카카오 길찾기 */
    private ChatResponse answerTraffic(ChatIntent intent) {
        String origin = intent.origin().strip();
        String destination = intent.destination().strip();
        if (origin.isEmpty() || destination.isEmpty() || origin.length() > 30 || destination.length() > 30) {
            return ChatResponse.text("출발지와 도착지를 함께 알려 주세요. 예: 대전역에서 충남대까지 많이 막혀?");
        }
        return trafficService.answer(origin, destination);
    }

    /** 유치원, 대형마트처럼 우리 DB에 없는 장소 → 카카오 장소 검색 */
    private ChatResponse recommendByPlace(ChatIntent intent) {
        List<String> places = intent.placeKeywords().stream()
                .map(String::strip)
                .filter(place -> !place.isEmpty() && place.length() <= 30)
                .distinct()
                .limit(MAX_PLACES)
                .toList();
        if (places.isEmpty()) {
            return ChatResponse.text("어떤 장소를 찾는지 알기 어려워요.\n" + EXAMPLES);
        }
        String names = "'" + String.join(", ", places) + "'";
        List<DongPlaces> top = placeRecommendService.recommend(DAEJEON, intent.district().sigunguCode(), places);
        if (top.isEmpty()) {
            return ChatResponse.text(names + " 검색 결과가 없어요. 다른 이름으로 물어봐 주세요.");
        }
        List<ChatResponse.Region> regions = top.stream()
                .map(p -> new ChatResponse.Region(p.dong().admCode(), p.dong().sigunguName(), p.dong().dongName(), reason(p)))
                .toList();
        String message = areaName(intent, regions.get(0).sigunguName()) + "에서 " + names + " 기준으로 찾은 동네예요.";
        if (places.size() > 1 && !top.get(0).hasAll()) {
            message += "\n모두 1km 안에 있는 동네는 없어서, 가장 비슷한 곳을 골랐어요.";
        }
        return new ChatResponse(message, regions,
                "카카오맵 검색 결과이고, 거리는 동네의 편의점·음식점이 모인 중심에서 잰 직선거리예요. 실제 운영 여부는 확인해 주세요.");
    }

    /** 장소가 여러 개면 장소마다 한 줄씩 */
    private static String reason(DongPlaces dong) {
        if (dong.places().size() == 1) {
            return reason(dong.places().get(0));
        }
        return dong.places().stream()
                .map(p -> p.keyword() + ": " + reason(p))
                .collect(Collectors.joining("\n"));
    }

    private static String reason(PlaceCount p) {
        String nearest = "가장 가까운 곳은 " + distance(p.nearestM()) + " (" + p.nearestName() + ")";
        if (p.countWithin1km() == 0) {
            return "1km 안에는 없고, " + nearest;
        }
        return "1km 안에 " + p.countWithin1km() + "곳" + (p.more() ? " 이상" : "") + ", " + nearest;
    }

    private static String distance(int meters) {
        return meters < 1000 ? meters + "m" : String.format("%.1fkm", meters / 1000.0);
    }

    /** 6개 항목으로 답할 수 있는 질문 → 기존 지역 추천 */
    private ChatResponse recommendByInfra(ChatIntent intent, String question) {
        Weights weights = aiService.parseConditions(question);
        List<ScoredRegion> top = regionRecommendService
                .recommend(DAEJEON, intent.district().sigunguCode(), weights).stream()
                .limit(PlaceRecommendService.TOP_N)
                .toList();
        if (top.isEmpty()) {
            return ChatResponse.text("조건에 맞는 동네를 찾지 못했어요.");
        }
        List<String> important = importantNames(weights);
        String basis = important.isEmpty() ? "모든 항목을 똑같이 보고" : String.join(", ", important) + "을(를) 중요하게 보고";
        return new ChatResponse(
                areaName(intent, top.get(0).sigunguName()) + "에서 " + basis + " 고른 동네예요.",
                top.stream()
                        .map(r -> new ChatResponse.Region(r.admCode(), r.sigunguName(), r.dongName(),
                                "총점 " + Math.round(r.score()) + "점"))
                        .toList(),
                "FitTown이 모은 공공데이터로 계산한 점수예요.");
    }

    private static String areaName(ChatIntent intent, String sigunguName) {
        return intent.district() == ChatIntent.District.ALL ? "대전" : sigunguName;
    }

    private static List<String> importantNames(Weights w) {
        List<String> names = new ArrayList<>();
        if (w.convenience() == 3) names.add("편의점");
        if (w.busStop() == 3) names.add("버스 정류장");
        if (w.hospital() == 3) names.add("병원");
        if (w.park() == 3) names.add("공원");
        if (w.restaurant() == 3) names.add("음식점");
        if (w.safety() == 3) names.add("안전");
        return names;
    }
}