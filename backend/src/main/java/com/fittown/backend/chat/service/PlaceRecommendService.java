package com.fittown.backend.chat.service;

import com.fittown.backend.chat.dto.DongCenter;
import com.fittown.backend.chat.dto.DongPlaces;
import com.fittown.backend.chat.kakao.KakaoLocalClient;
import com.fittown.backend.chat.kakao.KakaoPlace;
import com.fittown.backend.chat.kakao.PlaceQuery;
import com.fittown.backend.chat.repository.DongCenterRepository;
import jakarta.annotation.PreDestroy;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.stereotype.Service;

/** 우리 DB에 없는 장소(유치원, 대형마트 등)와 가까운 동 찾기. 동마다 카카오 장소 검색을 한 번씩 한다 */
@Service
public class PlaceRecommendService {

    public static final int TOP_N = 3;
    private static final int NEAR_M = 1000;

    private final DongCenterRepository centerRepository;
    private final KakaoLocalClient kakaoLocalClient;
    /** 대전 전체는 82번을 불러야 해서 8개씩 동시에 부른다 */
    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    public PlaceRecommendService(DongCenterRepository centerRepository, KakaoLocalClient kakaoLocalClient) {
        this.centerRepository = centerRepository;
        this.kakaoLocalClient = kakaoLocalClient;
    }

    /** 1km 안에 많은 순, 같으면 가장 가까운 곳까지의 거리가 짧은 순. 20km 안에 하나도 없는 동은 뺀다 */
    public List<DongPlaces> recommend(String sidoCode, String sigunguCode, String placeKeyword) {
        PlaceQuery query = PlaceQuery.from(placeKeyword);
        List<CompletableFuture<DongPlaces>> futures = centerRepository.findCenters(sidoCode, sigunguCode).stream()
                .map(dong -> CompletableFuture.supplyAsync(() -> search(dong, query), executor))
                .toList();
        try {
            return futures.stream()
                    .map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt(DongPlaces::countWithin1km).reversed()
                            .thenComparingInt(DongPlaces::nearestM)
                            .thenComparing(p -> p.dong().admCode()))
                    .limit(TOP_N)
                    .toList();
        } catch (CompletionException e) {
            futures.forEach(f -> f.cancel(true));   // 하나라도 실패하면 순위가 틀리므로 전체를 실패로 처리
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }

    private DongPlaces search(DongCenter dong, PlaceQuery query) {
        List<KakaoPlace> found = kakaoLocalClient.findNearest(query, dong.lat(), dong.lng());
        List<KakaoPlace> places = found.stream()
                .filter(p -> !p.name().contains("주차장") && !p.name().contains("충전소"))
                .toList();
        if (places.isEmpty()) {
            return null;
        }
        int near = (int) places.stream().filter(p -> p.distanceM() <= NEAR_M).count();
        // 받은 15곳이 모두 1km 안이면 그 뒤에 더 있을 수 있다
        boolean more = found.size() == KakaoLocalClient.MAX_RESULTS
                && found.get(found.size() - 1).distanceM() <= NEAR_M;
        KakaoPlace nearest = places.get(0);
        return new DongPlaces(dong, near, more, nearest.name(), nearest.distanceM());
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}