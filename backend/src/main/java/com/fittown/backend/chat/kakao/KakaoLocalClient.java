package com.fittown.backend.chat.kakao;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 카카오 장소 검색. 질문이 올 때마다 새로 조회하고, 결과를 DB나 메모리에 저장하지 않는다. (카카오 정책)
 */
@Component
public class KakaoLocalClient {

    private static final Logger log = LoggerFactory.getLogger(KakaoLocalClient.class);

    /** 한 번에 받을 수 있는 최대 개수 */
    public static final int MAX_RESULTS = 15;
    private static final int RADIUS_M = 20_000;   // 카카오가 허용하는 최대 반경

    private final RestClient kakaoRestClient;
    private final KakaoProperties properties;

    public KakaoLocalClient(RestClient kakaoRestClient, KakaoProperties properties) {
        this.kakaoRestClient = kakaoRestClient;
        this.properties = properties;
    }

    /** 기준점에서 가까운 순으로 최대 15곳 */
    public List<KakaoPlace> findNearest(PlaceQuery query, double lat, double lng) {
        if (!hasRestKey()) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "카카오 REST 키가 설정되지 않았습니다");
        }
        try {
            return call(query, lat, lng);
        } catch (RestClientException e) {
            try {
                return call(query, lat, lng);   // 동네 수만큼 여러 번 부르므로 잠깐의 실패는 한 번 더 시도
            } catch (RestClientException retry) {
                log.warn("카카오 장소 검색 실패: {}", retry.getClass().getSimpleName());
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "장소를 검색하지 못했어요. 잠시 후 다시 시도해 주세요");
            }
        }
    }

    private List<KakaoPlace> call(PlaceQuery query, double lat, double lng) {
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
                .header("Authorization", "KakaoAK " + properties.restKey())
                .retrieve()
                .body(SearchResponse.class);
        if (response == null || response.documents() == null) {
            return List.of();
        }
        return response.documents().stream()
                .map(d -> new KakaoPlace(d.placeName(), Integer.parseInt(d.distance())))
                .toList();
    }

    private boolean hasRestKey() {
        String key = properties.restKey();
        return key != null && !key.isBlank() && !key.startsWith("여기에");
    }

    private record SearchResponse(List<Document> documents) {
    }

    private record Document(@JsonProperty("place_name") String placeName, String distance) {
    }
}