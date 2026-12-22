// FacilityCounts.java
package com.fittown.backend.region.dto;

/** 동 안의 시설 수. police 는 지구대·파출소 */
public record FacilityCounts(int convenience, int busStop, int hospital, int park, int restaurant,
                             int cctv, int police) {}