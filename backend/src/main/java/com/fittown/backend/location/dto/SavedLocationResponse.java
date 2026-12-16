package com.fittown.backend.location.dto;

import java.time.OffsetDateTime;

/**
 * 저장된 위치 한 건
 * @param dongName 좌표가 속한 행정동 (저장할 때가 아니라 조회할 때 regions 에서 계산)
 */
public record SavedLocationResponse(
        long id, String alias, double lat, double lng, String dongName, OffsetDateTime createdAt) {
}