package com.fittown.backend.chat.kakao;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 카카오모빌리티 자동차 길찾기. 결과를 저장하지 않는다 */
@Component
public class KakaoNaviClient {

    private static final DateTimeFormatter DEPARTURE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final int SUCCESS = 0;

    private final RestClient kakaoNaviRestClient;
    private final KakaoProperties properties;

    public KakaoNaviClient(RestClient kakaoNaviRestClient, KakaoProperties properties) {
        this.kakaoNaviRestClient = kakaoNaviRestClient;
        this.properties = properties;
    }

    /**
     * 자동차로 걸리는 시간. 길을 찾을 수 없으면 빈 값 (예: 출발지와 도착지가 같음)
     *
     * @param departure 출발 시각 (한국 시간, 지금 이후). null이면 지금 출발
     */
    public Optional<DriveResult> drive(KakaoPoint from, KakaoPoint to, LocalDateTime departure) {
        return KakaoRetry.call(() -> request(from, to, departure), "길찾기 정보를 받지 못했어요. 잠시 후 다시 시도해 주세요");
    }

    private Optional<DriveResult> request(KakaoPoint from, KakaoPoint to, LocalDateTime departure) {
        NaviResponse response = kakaoNaviRestClient.get()
                .uri(builder -> {
                    builder.path(departure == null ? "/v1/directions" : "/v1/future/directions")
                            .queryParam("origin", from.lng() + "," + from.lat())
                            .queryParam("destination", to.lng() + "," + to.lat())
                            .queryParam("summary", true);
                    if (departure != null) {
                        builder.queryParam("departure_time", departure.format(DEPARTURE));
                    }
                    return builder.build();
                })
                .header("Authorization", properties.authorization())
                .retrieve()
                .body(NaviResponse.class);
        if (response == null || response.routes() == null) {
            return Optional.empty();
        }
        return response.routes().stream()
                .filter(route -> route.resultCode() == SUCCESS && route.summary() != null)
                .findFirst()
                .map(route -> new DriveResult(route.summary().duration(), route.summary().distance()));
    }

    private record NaviResponse(List<Route> routes) {
    }

    private record Route(@JsonProperty("result_code") int resultCode, Summary summary) {
    }

    /** duration은 초, distance는 미터 */
    private record Summary(int duration, int distance) {
    }
}
