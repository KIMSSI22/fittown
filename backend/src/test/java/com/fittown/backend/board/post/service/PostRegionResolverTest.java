package com.fittown.backend.board.post.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostRegionRepository;
import com.fittown.backend.common.exception.BusinessException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PostRegionResolverTest {

    private static final String DONG = "3020051000";
    private static final String SIGUNGU = "30200";
    private static final String SIDO = "30";

    private PostRegionRepository repository;
    private PostRegionResolver resolver;

    @BeforeEach
    void setUp() {
        repository = mock(PostRegionRepository.class);
        resolver = new PostRegionResolver(repository);
        when(repository.findSigunguCodeOfDong(DONG)).thenReturn(Optional.of(SIGUNGU));
        when(repository.findSidoCodeOfSigungu(SIGUNGU)).thenReturn(Optional.of(SIDO));
        when(repository.sidoExists(SIDO)).thenReturn(true);
    }

    @Test
    void 아무것도_안_보내면_지역_없음() {
        assertEquals(PostRegion.NONE, resolver.resolve(null, null, null));
    }

    @Test
    void 빈_문자열은_보내지_않은_것으로_본다() {
        assertEquals(PostRegion.NONE, resolver.resolve("", " ", ""));
    }

    @Test
    void 동만_보내도_상위_코드를_채운다() {
        assertEquals(new PostRegion(SIDO, SIGUNGU, DONG), resolver.resolve(null, null, DONG));
    }

    @Test
    void 시군구만_보내면_시도를_채운다() {
        assertEquals(new PostRegion(SIDO, SIGUNGU, null), resolver.resolve(null, SIGUNGU, null));
    }

    @Test
    void 시도만_보낼_수_있다() {
        assertEquals(new PostRegion(SIDO, null, null), resolver.resolve(SIDO, null, null));
    }

    @Test
    void 상위_코드를_같이_보내도_맞으면_통과() {
        assertEquals(new PostRegion(SIDO, SIGUNGU, DONG), resolver.resolve(SIDO, SIGUNGU, DONG));
    }

    @Test
    void 상위_코드가_소속과_다르면_오류() {
        assertThrows(BusinessException.class, () -> resolver.resolve(null, "30170", DONG));
        assertThrows(BusinessException.class, () -> resolver.resolve("11", SIGUNGU, null));
    }

    @Test
    void 없는_지역이면_오류() {
        when(repository.findSigunguCodeOfDong("3020099999")).thenReturn(Optional.empty());
        when(repository.findSidoCodeOfSigungu("99999")).thenReturn(Optional.empty());
        when(repository.sidoExists("99")).thenReturn(false);

        assertThrows(BusinessException.class, () -> resolver.resolve(null, null, "3020099999"));
        assertThrows(BusinessException.class, () -> resolver.resolve(null, "99999", null));
        assertThrows(BusinessException.class, () -> resolver.resolve("99", null, null));
    }

    @Test
    void 코드_형식이_틀리면_오류() {
        assertThrows(BusinessException.class, () -> resolver.resolve(null, null, "12"));
        assertThrows(BusinessException.class, () -> resolver.resolve(null, "abc", null));
        assertThrows(BusinessException.class, () -> resolver.resolve("3", null, null));
    }
}