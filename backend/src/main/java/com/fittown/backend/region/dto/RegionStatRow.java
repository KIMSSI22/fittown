package com.fittown.backend.region.dto;

public record RegionStatRow(
        String admCode,
        String sigunguName,
        String dongName,
        String categoryCode,
        int count,
        double density) {}