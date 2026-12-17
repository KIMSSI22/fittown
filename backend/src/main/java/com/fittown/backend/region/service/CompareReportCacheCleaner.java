package com.fittown.backend.region.service;

import com.fittown.backend.region.repository.CompareReportCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 보관 기간(30일)이 지난 AI 지역 비교 리포트 캐시를 매일 새벽에 지운다 */
@Component
public class CompareReportCacheCleaner {

    private static final Logger log = LoggerFactory.getLogger(CompareReportCacheCleaner.class);

    private final CompareReportCacheRepository repository;

    public CompareReportCacheCleaner(CompareReportCacheRepository repository) {
        this.repository = repository;
    }

    @Scheduled(cron = "0 30 3 * * *") // 매일 03:30
    public void deleteExpired() {
        int deleted = repository.deleteExpired();
        log.info("지역 비교 캐시 정리: {}건 삭제", deleted);
    }
}