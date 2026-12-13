package com.fittown.backend.route.tmap;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.route.dto.LatLng;
import com.fittown.backend.route.dto.WalkOption;
import com.fittown.backend.route.dto.WalkRoute;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * TMAP 보행자 경로 API 호출.
 * - 하루 호출 수를 세서 한도를 넘으면 부르지 않는다 (TmapUsageCounter)
 * - 같은 출발·도착·옵션은 1시간 동안 메모리에 저장한 결과를 다시 쓴다.
 *   TMAP 약관상 결과는 24시간까지만 쓸 수 있어서 DB에는 저장하지 않는다.
 */
@Component
public class TmapClient {

    private static final Logger log = LoggerFactory.getLogger(TmapClient.class);

    private static final String PATH = "/tmap/routes/pedestrian?version=1&format=json";
    private static final Duration CACHE_TTL = Duration.ofHours(1);
    private static final int CACHE_MAX = 1000;

    // TMAP facilityType 값
    private static final String UNDERPASS = "14";
    private static final String CROSSWALK = "15";
    private static final String STAIRS = "17";
    // TMAP roadType 21: 차도와 인도가 분리되고 중앙선이 있는 도로 (큰길)
    private static final int MAIN_ROAD_TYPE = 21;

    private final RestClient tmapRestClient;
    private final TmapProperties properties;
    private final TmapUsageCounter usageCounter;
    private final Map<String, CachedRoute> cache = new ConcurrentHashMap<>();

    public TmapClient(RestClient tmapRestClient, TmapProperties properties, TmapUsageCounter usageCounter) {
        this.tmapRestClient = tmapRestClient;
        this.properties = properties;
        this.usageCounter = usageCounter;
    }

    /** 출발지에서 도착지까지 도보 경로 한 개 */
    public WalkRoute walkRoute(LatLng start, LatLng end, WalkOption option) {
        String key = cacheKey(start, end, option);
        CachedRoute cached = cache.get(key);
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return cached.route();
        }

        if (!hasAppKey()) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "TMAP 키가 설정되지 않았습니다");
        }
        if (!usageCounter.tryAcquire()) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "오늘 TMAP 호출 한도를 넘었습니다");
        }

        TmapResponse response = call(start, end, option);
        WalkRoute route = toWalkRoute(response);

        if (cache.size() >= CACHE_MAX) {
            cache.clear(); // 단순하게: 너무 많이 쌓이면 비운다
        }
        cache.put(key, new CachedRoute(route, Instant.now().plus(CACHE_TTL)));
        return route;
    }

    /** 오늘 남은 호출 수 */
    public int remainingCalls() {
        return usageCounter.remaining();
    }

    private TmapResponse call(LatLng start, LatLng end, WalkOption option) {
        Map<String, Object> body = Map.of(
                "startX", start.lng(), "startY", start.lat(),
                "endX", end.lng(), "endY", end.lat(),
                "startName", "start", "endName", "end",   // 필수 값이라 아무 이름이나 넣는다
                "searchOption", option.code(),
                "reqCoordType", "WGS84GEO",
                "resCoordType", "WGS84GEO");
        try {
            TmapResponse response = tmapRestClient.post()
                    .uri(PATH)
                    .header("appKey", properties.appKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(TmapResponse.class);
            if (response == null || response.features() == null || response.features().isEmpty()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "TMAP 경로 결과가 없습니다");
            }
            return response;
        } catch (RestClientException e) {
            // 키나 좌표가 응답에 섞일 수 있어서 메시지만 남긴다
            log.warn("TMAP 호출 실패: {}", e.getMessage());
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "도보 경로를 가져오지 못했습니다");
        }
    }

    private WalkRoute toWalkRoute(TmapResponse response) {
        int distance = 0;
        int time = 0;
        List<LatLng> path = new ArrayList<>();
        int underpass = 0;
        int stairs = 0;
        int crosswalk = 0;
        int mainRoad = 0;
        String prevFacility = null;

        for (TmapResponse.Feature feature : response.features()) {
            TmapResponse.Properties p = feature.properties();
            if (p != null && p.totalDistance() != null) {   // 첫 피처에만 있음
                distance = p.totalDistance();
                time = p.totalTime() == null ? 0 : p.totalTime();
            }

            // 시설은 Point(회전 지점)와 LineString(구간) 모두에 붙어 있다.
            // 예: 계단은 Point 에만 있을 때가 있다. 같은 시설이 연달아 나오면 1개로 센다
            String facility = p == null ? null : p.facilityType();
            if (facility != null && !facility.isEmpty()) {
                if (!facility.equals(prevFacility)) {
                    switch (facility) {
                        case UNDERPASS -> underpass++;
                        case STAIRS -> stairs++;
                        case CROSSWALK -> crosswalk++;
                        default -> { }
                    }
                }
                prevFacility = facility;
            }

            // 경로 좌표와 큰길 거리는 LineString 에서만
            if (feature.geometry() != null && "LineString".equals(feature.geometry().type())) {
                for (Object point : feature.geometry().coordinates()) {
                    LatLng latLng = toLatLng(point);
                    if (path.isEmpty() || !path.get(path.size() - 1).equals(latLng)) {
                        path.add(latLng);   // 구간이 이어지는 지점은 한 번만
                    }
                }
                if (p != null && p.distance() != null && p.roadType() != null
                        && p.roadType() == MAIN_ROAD_TYPE) {
                    mainRoad += p.distance();
                }
            }
        }
        return new WalkRoute(distance, time, path, underpass, stairs, crosswalk, mainRoad);
    }

    /** [경도, 위도] → LatLng */
    private static LatLng toLatLng(Object point) {
        List<?> xy = (List<?>) point;
        double lng = ((Number) xy.get(0)).doubleValue();
        double lat = ((Number) xy.get(1)).doubleValue();
        return new LatLng(lat, lng);
    }

    /** 약 1m 단위로 반올림해서, 거의 같은 위치는 같은 요청으로 본다 */
    private static String cacheKey(LatLng start, LatLng end, WalkOption option) {
        return String.format("%.5f,%.5f>%.5f,%.5f:%s",
                start.lat(), start.lng(), end.lat(), end.lng(), option.code());
    }

    private boolean hasAppKey() {
        String key = properties.appKey();
        return key != null && !key.isBlank() && !key.startsWith("여기에");
    }

    private record CachedRoute(WalkRoute route, Instant expiresAt) {
    }
}