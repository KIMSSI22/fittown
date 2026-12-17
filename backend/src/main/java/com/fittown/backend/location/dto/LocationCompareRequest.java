package com.fittown.backend.location.dto;

import com.fittown.backend.ai.dto.Weights;
import jakarta.validation.constraints.NotNull;

/**
 * 저장된 위치 두 곳 비교.
 *
 * @param idA     위치 1 (저장된 위치 id)
 * @param idB     위치 2 (저장된 위치 id)
 * @param weights 6개 항목 중요도. 보내지 않으면 모두 2
 */
public record LocationCompareRequest(@NotNull Long idA, @NotNull Long idB, Weights weights) {
}