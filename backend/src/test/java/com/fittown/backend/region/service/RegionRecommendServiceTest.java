package com.fittown.backend.region.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionStatRow;
import com.fittown.backend.region.dto.ScoredRegion;
import com.fittown.backend.region.repository.RegionStatQueryRepository;
import com.fittown.backend.region.scoring.RegionScorer;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegionRecommendServiceTest {

    private static final Weights DEFAULT = new Weights(2, 2, 2, 2, 2, 2);

    private final RegionStatQueryRepository repository = mock(RegionStatQueryRepository.class);
    private final RegionRecommendService service = new RegionRecommendService(repository, new RegionScorer());

    /** 점수 항목(편의점~CCTV)이 모두 같은 개수·밀도인 동. 경찰은 필요한 테스트에서 따로 넣는다 */
    private List<RegionStatRow> dong(String adm, int count, double density) {
        List<RegionStatRow> rows = new ArrayList<>();
        for (ScoreCategory c : ScoreCategory.values()) {
            if (!c.isScored()) {
                continue;
            }
            rows.add(new RegionStatRow(adm, "테스트구", "동" + adm, c.name(), count, density));
        }
        return rows;
    }

    /** strong 카테고리만 만점이고 나머지는 0인 동 */
    private List<RegionStatRow> dongStrongIn(String adm, ScoreCategory strong) {
        List<RegionStatRow> rows = new ArrayList<>();
        for (ScoreCategory c : ScoreCategory.values()) {
            boolean isStrong = c == strong;
            rows.add(new RegionStatRow(adm, "테스트구", "동" + adm, c.name(), isStrong ? 100000 : 0, isStrong ? 100000 : 0));
        }
        return rows;
    }

    private List<RegionStatRow> merge(List<RegionStatRow>... groups) {
        List<RegionStatRow> all = new ArrayList<>();
        for (List<RegionStatRow> g : groups) {
            all.addAll(g);
        }
        return all;
    }

    @Test
    void 점수가_높은_순으로_정렬된다() {
        when(repository.findStats("30", null))
                .thenReturn(merge(dong("3011000001", 0, 0), dong("3011000002", 100000, 100000), dong("3011000003", 5, 5)));

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result).extracting(ScoredRegion::admCode)
                .containsExactly("3011000002", "3011000003", "3011000001");
        assertThat(result.get(0).score()).isGreaterThan(result.get(1).score());
    }

    @Test
    void 상위_5개만_돌려준다() {
        List<RegionStatRow> rows = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            rows.addAll(dong("301100000" + i, i, i));   // i 가 클수록 점수가 높다
        }
        when(repository.findStats("30", null)).thenReturn(rows);

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result).hasSize(5);
        assertThat(result.get(0).admCode()).isEqualTo("3011000007");
        assertThat(result.get(4).admCode()).isEqualTo("3011000003");
    }

    @Test
    void 동점이면_행정동코드_오름차순() {
        when(repository.findStats("30", null))
                .thenReturn(merge(dong("3011000002", 10, 10), dong("3011000001", 10, 10)));

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result).extracting(ScoredRegion::admCode).containsExactly("3011000001", "3011000002");
    }

    @Test
    void 가중치에_따라_순위가_바뀐다() {
        when(repository.findStats("30", null)).thenReturn(
                merge(dongStrongIn("3011000001", ScoreCategory.CONVENIENCE), dongStrongIn("3011000002", ScoreCategory.PARK)));

        List<ScoredRegion> convenienceFirst = service.recommend("30", null, new Weights(3, 1, 1, 1, 1, 1));
        List<ScoredRegion> parkFirst = service.recommend("30", null, new Weights(1, 1, 1, 3, 1, 1));

        assertThat(convenienceFirst.get(0).admCode()).isEqualTo("3011000001");
        assertThat(parkFirst.get(0).admCode()).isEqualTo("3011000002");
    }

    @Test
    void 모르는_카테고리_행이_섞여도_오류없이_무시한다() {
        List<RegionStatRow> rows = dong("3011000001", 10, 10);
        rows.add(new RegionStatRow("3011000001", "테스트구", "동3011000001", "UNKNOWN", 3, 3));
        when(repository.findStats("30", null)).thenReturn(rows);

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).stats()).hasSize(6);
    }

    @Test
    void 경찰_행은_통계에_담긴다() {
        List<RegionStatRow> rows = dong("3011000001", 10, 10);
        rows.add(new RegionStatRow("3011000001", "테스트구", "동3011000001", "POLICE", 3, 3));
        when(repository.findStats("30", null)).thenReturn(rows);

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result.get(0).stats()).hasSize(7);
        assertThat(result.get(0).stats().get(ScoreCategory.POLICE).count()).isEqualTo(3);
    }

    @Test
    void 경찰이_있는_동이_점수가_조금_더_높다() {
        // 나머지가 같고 한 곳만 경찰 2곳 → 안전 점수 +10, 안전 가중치 2 → 최종 점수 차이 2*10/12
        List<RegionStatRow> withPolice = dong("3011000001", 10, 10);
        withPolice.add(new RegionStatRow("3011000001", "테스트구", "동3011000001", "POLICE", 2, 2));
        when(repository.findStats("30", null))
                .thenReturn(merge(withPolice, dong("3011000002", 10, 10)));

        List<ScoredRegion> result = service.recommend("30", null, DEFAULT);

        assertThat(result).extracting(ScoredRegion::admCode).containsExactly("3011000001", "3011000002");
        assertThat(result.get(0).score() - result.get(1).score()).isCloseTo(20.0 / 12, within(0.001));
    }

    @Test
    void 후보가_없으면_빈_목록() {
        when(repository.findStats("30", "30110")).thenReturn(List.of());

        assertThat(service.recommend("30", "30110", DEFAULT)).isEmpty();
    }
}