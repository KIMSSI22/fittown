package com.fittown.backend.region.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.region.dto.RecommendRequest;
import com.fittown.backend.region.repository.RegionGeometryRepository;
import org.junit.jupiter.api.Test;

class RegionRecommendFacadeTest {

    private final RegionRecommendFacade facade = new RegionRecommendFacade(
            mock(RegionRecommendService.class), mock(RegionGeometryRepository.class));

    @Test
    void 요청_본문이_없으면_거부() {
        assertThatThrownBy(() -> facade.recommend(null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void 시도_코드_형식이_틀리면_거부() {
        assertThatThrownBy(() -> facade.recommend(new RecommendRequest("3", null, null)))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> facade.recommend(new RecommendRequest(null, null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 시군구가_다른_시도에_속하면_거부() {
        assertThatThrownBy(() -> facade.recommend(new RecommendRequest("30", "11110", null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 가중치가_범위를_벗어나면_거부() {
        assertThatThrownBy(() -> facade.recommend(new RecommendRequest("30", null, new Weights(4, 2, 2, 2, 2, 2))))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> facade.recommend(new RecommendRequest("30", null, new Weights(0, 0, 0, 0, 0, 0))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void 후보가_없으면_빈_결과() {
        // mock 서비스는 빈 목록을 돌려주므로 검증을 통과하면 빈 결과가 나온다
        assertThat(facade.recommend(new RecommendRequest("30", "30200", null)).regions()).isEmpty();
    }
}