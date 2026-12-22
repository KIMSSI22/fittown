package com.fittown.backend.route.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RouteServiceTest {

    // 둔산동 근처 약 760m 떨어진 두 점
    private static final RouteSearchRequest REQUEST = new RouteSearchRequest(36.3504, 127.3845, 36.3551, 127.3786);

    private TmapClient tmap;
    private RouteQueryRepository repository;
    private RouteService service;

    @BeforeEach
    void setUp() {
        tmap = mock(TmapClient.class);
        repository = mock(RouteQueryRepository.class);
        service = new RouteService(tmap, repository);
    }

    @Test
    void 안전_우선은_후보_중_안전_점수가_가장_높은_경로를_고른다() {
        // 경로마다 첫 좌표를 다르게 해서 어떤 경로인지 구분한다
        stub(WalkOption.RECOMMEND, route(900, 1), 2);
        stub(WalkOption.MAIN_ROAD, route(1000, 2), 3);
        stub(WalkOption.SHORTEST, route(800, 3), 20);   // CCTV 는 가장 많지만 안전 우선 후보가 아니다
        stub(WalkOption.NO_STAIRS, route(950, 4), 9);   // 후보 중 CCTV 밀도가 가장 높다

        RouteSearchResponse response = service.search(REQUEST);

        assertThat(response.routes()).extracting(RouteCard::type)
                .containsExactly(RouteType.SAFE, RouteType.SHORTEST, RouteType.MAIN_ROAD);
        RouteCard safe = response.routes().get(0);
        assertThat(safe.distanceM()).isEqualTo(950);
        assertThat(safe.cctvCount()).isEqualTo(9);
        assertThat(safe.cctvs()).hasSize(9);
        assertThat(response.routes().get(1).distanceM()).isEqualTo(800);
        assertThat(response.routes().get(2).distanceM()).isEqualTo(1000);
    }

    @Test
    void 안전_점수가_같으면_더_짧은_경로를_고른다() {
        stub(WalkOption.RECOMMEND, route(1000, 1), 0);
        stub(WalkOption.MAIN_ROAD, route(1200, 2), 0);
        stub(WalkOption.SHORTEST, route(800, 3), 0);
        stub(WalkOption.NO_STAIRS, route(900, 4), 0);

        RouteCard safe = service.search(REQUEST).routes().get(0);

        assertThat(safe.distanceM()).isEqualTo(900);
    }

    @Test
    void 경로_주변_경찰은_안전_점수에_더해져_안전_우선_선택에_영향을_준다() {
        // CCTV 와 큰길이 없어 기본 점수는 모두 0점. 경찰 2곳이 있는 경로만 10점이 된다
        stub(WalkOption.RECOMMEND, route(900, 1), 0);
        stub(WalkOption.MAIN_ROAD, route(1200, 2), 0, 2);
        stub(WalkOption.SHORTEST, route(800, 3), 0);
        stub(WalkOption.NO_STAIRS, route(950, 4), 0);

        RouteCard safe = service.search(REQUEST).routes().get(0);

        assertThat(safe.distanceM()).isEqualTo(1200);   // 더 길어도 경찰 가산점으로 안전 점수가 가장 높다
        assertThat(safe.policeCount()).isEqualTo(2);
        assertThat(safe.polices()).hasSize(2);
        assertThat(safe.safetyScore()).isEqualTo(10);
    }

    @Test
    void 출발지와_도착지가_너무_가까우면_TMAP을_부르지_않고_400() {
        RouteSearchRequest same = new RouteSearchRequest(36.3504, 127.3845, 36.3504, 127.3846);

        assertThatThrownBy(() -> service.search(same))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
        verifyNoInteractions(tmap);
    }

    @Test
    void 직선거리가_10km를_넘으면_400() {
        RouteSearchRequest far = new RouteSearchRequest(36.3504, 127.3845, 36.4504, 127.3845); // 약 11km

        assertThatThrownBy(() -> service.search(far))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT);
        verifyNoInteractions(tmap);
    }

    private void stub(WalkOption option, WalkRoute route, int cctvCount) {
        stub(option, route, cctvCount, 0);
    }

    private void stub(WalkOption option, WalkRoute route, int cctvCount, int policeCount) {
        when(tmap.walkRoute(any(), any(), eq(option))).thenReturn(route);
        when(repository.findCctvsNear(route.path()))
                .thenReturn(Collections.nCopies(cctvCount, new LatLng(36.35, 127.38)));
        when(repository.findPoliceNear(route.path()))
                .thenReturn(Collections.nCopies(policeCount, new LatLng(36.351, 127.381)));
    }

    /** 큰길·지하보도 없는 경로. id 로 첫 좌표를 바꿔 경로끼리 구분한다 */
    private static WalkRoute route(int distanceM, int id) {
        List<LatLng> path = List.of(new LatLng(36.35 + id * 0.001, 127.38), new LatLng(36.355, 127.379));
        return new WalkRoute(distanceM, distanceM, path, 0, 0, 0, 0);
    }
}