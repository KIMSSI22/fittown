package com.fittown.backend.location.service;

import static com.fittown.backend.location.service.LocationScore.*;
import static org.junit.jupiter.api.Assertions.*;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyGrade;
import org.junit.jupiter.api.Test;

class LocationScoreTest {

    @Test
    void 거리_점수_경계값() {
        assertEquals(100, distanceScore(100));
        assertEquals(80, distanceScore(101));
        assertEquals(80, distanceScore(200));
        assertEquals(50, distanceScore(201));
        assertEquals(50, distanceScore(500));
        assertEquals(20, distanceScore(501));
        assertEquals(20, distanceScore(1000));
        assertEquals(0, distanceScore(1001));
        assertEquals(0, distanceScore(null));   // 2km 초과, 시설 없음
    }

    @Test
    void 안전등급_경계값() {
        assertEquals(SafetyGrade.HIGH, safetyGrade(24));
        assertEquals(SafetyGrade.MID, safetyGrade(23));
        assertEquals(SafetyGrade.MID, safetyGrade(5));
        assertEquals(SafetyGrade.LOW, safetyGrade(4));
    }

    @Test
    void 경찰_1곳은_CCTV_3대로_센다() {
        assertEquals(5, effectiveCctv(2, 1));
        assertEquals(6, effectiveCctv(0, 2));
        assertEquals(12, effectiveCctv(12, 0));   // 경찰이 없으면 CCTV 수 그대로
    }

    @Test
    void 경찰을_더하면_안전등급이_오를_수_있다() {
        assertEquals(SafetyGrade.LOW, safetyGrade(effectiveCctv(1, 1)));    // 1 + 3 = 4
        assertEquals(SafetyGrade.MID, safetyGrade(effectiveCctv(2, 1)));    // 2 + 3 = 5
        assertEquals(SafetyGrade.MID, safetyGrade(effectiveCctv(20, 1)));   // 20 + 3 = 23
        assertEquals(SafetyGrade.HIGH, safetyGrade(effectiveCctv(21, 1)));  // 21 + 3 = 24
    }

    @Test
    void 총점은_중요도로_가중평균() {
        // 점수: 편의점 100, 정류장 80, 병원 50, 공원 20, 음식점 0, 안전 60
        // 모두 2: 620 / 12 = 51.67 → 52
        assertEquals(52, totalScore(DEFAULT_WEIGHTS, 100, 80, 50, 20, 0, 60));
        // 안전만 3, 나머지 1: (250 + 180) / 8 = 53.75 → 54
        assertEquals(54, totalScore(new Weights(1, 1, 1, 1, 1, 3), 100, 80, 50, 20, 0, 60));
    }

    @Test
    void 중요도는_1에서_3() {
        assertTrue(isValid(DEFAULT_WEIGHTS));
        assertFalse(isValid(new Weights(0, 2, 2, 2, 2, 2)));
        assertFalse(isValid(new Weights(2, 2, 2, 2, 2, 4)));
    }
}