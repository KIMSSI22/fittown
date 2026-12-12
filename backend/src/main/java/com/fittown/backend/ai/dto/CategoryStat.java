package com.fittown.backend.ai.dto;

/**
 * @param categoryCode  infra_categories.code (예: CONVENIENCE)
 * @param categoryName  화면 이름 (예: 편의점)
 * @param count         동 안의 시설 수
 * @param densityPerKm2 1km²당 시설 수
 */
public record CategoryStat(String categoryCode, String categoryName, int count, double densityPerKm2) {}