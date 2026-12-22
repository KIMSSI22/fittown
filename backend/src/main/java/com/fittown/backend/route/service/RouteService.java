package com.fittown.backend.route.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.route.dto.LatLng;
import com.fittown.backend.route.dto.RouteSearchRequest;
import com.fittown.backend.route.dto.RouteSearchResponse;
import com.fittown.backend.route.dto.RouteSearchResponse.RouteCard;
import com.fittown.backend.route.dto.RouteType;
import com.fittown.backend.route.dto.WalkOption;
import com.fittown.backend.route.dto.WalkRoute;
import com.fittown.backend.route.repository.RouteQueryRepository;
import com.fittown.backend.route.tmap.TmapClient;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * 도보 길찾기. TMAP 옵션 4개로 경로를 받아서 카드 3개를 만든다.
 * - 거리 우선 = 최단, 큰 길 우선 = 대로 우선
 * - 안전 우선 = 추천, 대로 우선, 계단 제외 중 안전 점수가 가장 높은 경로 (같으면 짧은 쪽)
 * TMAP 결과는 TmapClient 메모리 캐시에만 두고 DB에는 저장하지 않는다.
 */
@Service
public class RouteService {

    static final int MIN_DISTANCE_M = 20;      // 이보다 가까우면 길찾기가 의미 없다
    static final int MAX_DISTANCE_M = 10_000;  // 도보 길찾기는 직선 10km 까지만

    private static final List<WalkOption> SAFE_CANDIDATES =
            List.of(WalkOption.RECOMMEND, WalkOption.MAIN_ROAD, WalkOption.NO_STAIRS);

    private final TmapClient tmapClient;
    private final RouteQueryRepository routeQueryRepository;

    public RouteService(TmapClient tmapClient, RouteQueryRepository routeQueryRepository) {
        this.tmapClient = tmapClient;
        this.routeQueryRepository = routeQueryRepository;
    }

    public RouteSearchResponse search(RouteSearchRequest request) {
        LatLng start = request.start();
        LatLng end = request.end();
        double straight = straightDistanceM(start, end);
        if (straight < MIN_DISTANCE_M) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "출발지와 도착지가 너무 가까워요");
        }
        if (straight > MAX_DISTANCE_M) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    "도보 길찾기는 직선거리 " + MAX_DISTANCE_M / 1000 + "km 이내만 할 수 있어요");
        }

        Map<WalkOption, Candidate> candidates = new EnumMap<>(WalkOption.class);
        for (WalkOption option : WalkOption.values()) {
            candidates.put(option, candidate(tmapClient.walkRoute(start, end, option)));
        }

        Candidate safest = SAFE_CANDIDATES.stream()
                .map(candidates::get)
                .max(Comparator.comparingInt(Candidate::safetyScore)
                        .thenComparing(c -> -c.route().distanceM()))
                .orElseThrow();

        return new RouteSearchResponse(Stream.of(
                card(RouteType.SAFE, safest),
                card(RouteType.SHORTEST, candidates.get(WalkOption.SHORTEST)),
                card(RouteType.MAIN_ROAD, candidates.get(WalkOption.MAIN_ROAD))).toList());
    }

    private Candidate candidate(WalkRoute route) {
        List<LatLng> cctvs = routeQueryRepository.findCctvsNear(route.path());
        List<LatLng> polices = routeQueryRepository.findPoliceNear(route.path());
        int base = RouteSafety.score(route.distanceM(), cctvs.size(), route.mainRoadM(), route.underpassCount());
        int score = RouteSafety.addPolice(base, polices.size());
        return new Candidate(route, cctvs, polices, score);
    }

    private static RouteCard card(RouteType type, Candidate c) {
        WalkRoute r = c.route();
        return new RouteCard(type, r.distanceM(), r.timeSec(), c.safetyScore(), c.cctvs().size(),
                c.polices().size(), r.crosswalkCount(), r.stairsCount(), r.underpassCount(), r.path(),
                c.cctvs(), c.polices());
    }

    /** 두 점 사이 직선거리 (m, 하버사인) */
    static double straightDistanceM(LatLng a, LatLng b) {
        double r = 6_371_000;
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLng = Math.toRadians(b.lng() - a.lng());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    private record Candidate(WalkRoute route, List<LatLng> cctvs, List<LatLng> polices, int safetyScore) {
    }
}