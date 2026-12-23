package com.fittown.backend.chat.kakao;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 카카오 장소 검색. 질문이 올 때마다 새로 조회하고, 결과를 DB나 메모리에 저장하지 않는다. (카카오 정책)
 */
@Component
public class KakaoLocalClient {

    /** 한 번에 받을 수 있는 최대 개수 */
    public static final int MAX_RESULTS = 15;
    private static final int RADIUS_M = 20_000;   // 카카오가 허용하는 최대 반경
    private static final double DAEJEON_LAT = 36.3504;   // 대전시청
    private static final double DAEJEON_LNG = 127.3845;
    private static final String FAIL_MESSAGE = "장소를 검색하지 못했어요. 잠시 후 다시 시도해 주세요";

    private final RestClient kakaoRestClient;
    private final KakaoProperties properties;

    public KakaoLocalClient(RestClient kakaoRestClient, KakaoProperties properties) {
        this.kakaoRestClient = kakaoRestClient;
        this.properties = properties;
    }

    /** 기준점에서 가까운 순으로 최대 15곳 */
    public List<KakaoPlace> findNearest(PlaceQuery query, double lat, double lng) {
        return KakaoRetry.call(() -> searchNearest(query, lat, lng), FAIL_MESSAGE);
    }

    /** 이름으로 대전에서 한 곳 찾기. "둔산동" 같은 동네 이름은 주소로, 나머지는 장소 이름으로 찾는다 */
    public Optional<KakaoPoint> findPoint(String name) {
        if (name.matches(".*[동구읍면]")) {
            Optional<KakaoPoint> area = KakaoRetry.call(() -> searchArea(name), FAIL_MESSAGE);
            if (area.isPresent()) {
                return area;
            }
        }
        return KakaoRetry.call(() -> searchByName(name), FAIL_MESSAGE);
    }

    private List<KakaoPlace> searchNearest(PlaceQuery query, double lat, double lng) {
        String path = query.keyword() == null ? "/v2/local/search/category.json" : "/v2/local/search/keyword.json";
        SearchResponse response = kakaoRestClient.get()
                .uri(builder -> {
                    builder.path(path)
                            .queryParam("x", lng).queryParam("y", lat)
                            .queryParam("radius", RADIUS_M)
                            .queryParam("sort", "distance")
                            .queryParam("size", MAX_RESULTS);
                    if (query.categoryCode() != null) {
                        builder.queryParam("category_group_code", query.categoryCode());
                    }
                    // 사용자가 쓴 말이 들어가므로 {query} 자리에 넣어 안전하게 인코딩한다
                    return query.keyword() == null
                            ? builder.build()
                            : builder.queryParam("query", "{query}").build(query.keyword());
                })
                .header("Authorization", properties.authorization())
                .retrieve()
                .body(SearchResponse.class);
        return documents(response).stream()
                .map(d -> new KakaoPlace(d.placeName(), Integer.parseInt(d.distance())))
                .toList();
    }

    private Optional<KakaoPoint> searchByName(String name) {
        SearchResponse response = kakaoRestClient.get()
                .uri(builder -> builder.path("/v2/local/search/keyword.json")
                        .queryParam("x", DAEJEON_LNG).queryParam("y", DAEJEON_LAT)
                        .queryParam("radius", RADIUS_M)
                        .queryParam("size", 1)
                        .queryParam("query", "{query}").build(name))
                .header("Authorization", properties.authorization())
                .retrieve()
                .body(SearchResponse.class);
        return documents(response).stream().findFirst()
                .map(d -> new KakaoPoint(d.placeName(), Double.parseDouble(d.y()), Double.parseDouble(d.x())));
    }

    private Optional<KakaoPoint> searchArea(String name) {
        SearchResponse response = kakaoRestClient.get()
                .uri(builder -> builder.path("/v2/local/search/address.json")
                        .queryParam("query", "{query}").build(name.startsWith("대전") ? name : "대전 " + name))
                .header("Authorization", properties.authorization())
                .retrieve()
                .body(SearchResponse.class);
        return documents(response).stream()
                .filter(d -> "REGION".equals(d.addressType()) && d.addressName().startsWith("대전"))
                .findFirst()
                .map(d -> new KakaoPoint(d.addressName(), Double.parseDouble(d.y()), Double.parseDouble(d.x())));
    }

    private static List<Document> documents(SearchResponse response) {
        return response == null || response.documents() == null ? List.of() : response.documents();
    }

    private record SearchResponse(List<Document> documents) {
    }

    /** 검색 종류마다 채워지는 값이 다르다. 없는 값은 null */
    private record Document(
            @JsonProperty("place_name") String placeName,
            @JsonProperty("address_name") String addressName,
            @JsonProperty("address_type") String addressType,
            String distance, String x, String y) {
    }
}