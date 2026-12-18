package com.fittown.backend.region.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.region.dto.DongResponse;
import com.fittown.backend.region.repository.RegionCodeRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegionServiceTest {

    private RegionCodeRepository repository;
    private RegionService service;

    @BeforeEach
    void setUp() {
        repository = mock(RegionCodeRepository.class);
        service = new RegionService(repository);
    }

    @Test
    void 시군구_코드가_없으면_오류() {
        assertThrows(BusinessException.class, () -> service.getDongs(null));
        verify(repository, never()).findDongs(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void 시군구_코드_형식이_틀리면_오류() {
        assertThrows(BusinessException.class, () -> service.getDongs("abc"));
        assertThrows(BusinessException.class, () -> service.getDongs("3020"));    // 4자리
        assertThrows(BusinessException.class, () -> service.getDongs("302000"));  // 6자리
    }

    @Test
    void 올바른_코드면_조회_결과를_돌려준다() {
        List<DongResponse> dongs = List.of(new DongResponse("3020051000", "관평동"));
        when(repository.findDongs("30200")).thenReturn(dongs);

        assertEquals(dongs, service.getDongs("30200"));
    }
}