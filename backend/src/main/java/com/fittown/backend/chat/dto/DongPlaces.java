package com.fittown.backend.chat.dto;

import java.util.List;

/**
 * 한 동에서 찾은 장소 요약.
 *
 * @param places 찾는 장소마다 하나씩, 질문에 나온 순서 (예: 맥도날드, 버거킹)
 */
public record DongPlaces(DongCenter dong, List<PlaceCount> places) {

    /**
     * @param keyword        찾는 장소
     * @param countWithin1km 생활 중심에서 1km 안에 있는 곳
     * @param more           검색 결과가 가득 차서 실제로는 더 있을 수 있으면 true
     */
    public record PlaceCount(String keyword, int countWithin1km, boolean more, String nearestName, int nearestM) {
    }

    /** 찾는 장소 중 1km 안에 있는 종류의 수. 맥도날드와 버거킹이 둘 다 있으면 2 */
    public int foundKinds() {
        return (int) places.stream().filter(p -> p.countWithin1km() > 0).count();
    }

    /** 찾는 장소가 모두 1km 안에 있는지 */
    public boolean hasAll() {
        return foundKinds() == places.size();
    }

    /** 가장 적은 장소의 개수 */
    public int minCount() {
        return places.stream().mapToInt(PlaceCount::countWithin1km).min().orElse(0);
    }

    /** 가장 멀리 가야 하는 장소까지의 거리 */
    public int farthestM() {
        return places.stream().mapToInt(PlaceCount::nearestM).max().orElse(0);
    }
}