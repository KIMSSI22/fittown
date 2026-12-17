package com.fittown.backend.region.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fittown.backend.region.repository.CompareReportCacheRepository;
import org.junit.jupiter.api.Test;

class CompareReportCacheCleanerTest {

    @Test
    void 실행하면_만료된_캐시를_지운다() {
        CompareReportCacheRepository repository = mock(CompareReportCacheRepository.class);

        new CompareReportCacheCleaner(repository).deleteExpired();

        verify(repository).deleteExpired();
    }
}