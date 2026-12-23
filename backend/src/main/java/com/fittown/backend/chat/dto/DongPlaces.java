package com.fittown.backend.chat.dto;

/**
 * 한 동에서 찾은 장소 요약.
 *
 * @param countWithin1km 생활 중심에서 1km 안에 있는 곳
 * @param more           검색 결과가 가득 차서 실제로는 더 있을 수 있으면 true
 */
public record DongPlaces(DongCenter dong, int countWithin1km, boolean more, String nearestName, int nearestM) {
}