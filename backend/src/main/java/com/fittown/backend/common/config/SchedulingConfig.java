package com.fittown.backend.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** @Scheduled 작업을 켠다 (예: 지역 비교 캐시 정리) */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}