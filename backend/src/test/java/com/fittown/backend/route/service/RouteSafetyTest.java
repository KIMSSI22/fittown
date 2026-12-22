package com.fittown.backend.route.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RouteSafetyTest {

    @Test
    void CCTV가_100m마다_1대이고_모두_큰길이면_만점() {
        assertThat(RouteSafety.score(1000, 10, 1000, 0)).isEqualTo(100);
    }

    @Test
    void CCTV_밀도가_절반이면_CCTV_점수도_절반() {
        // 70 × 0.5 + 30 × 0 = 35
        assertThat(RouteSafety.score(1000, 5, 0, 0)).isEqualTo(35);
    }

    @Test
    void 지하보도는_1곳마다_10점_감점하고_0점_밑으로는_내려가지_않는다() {
        assertThat(RouteSafety.score(1000, 10, 1000, 1)).isEqualTo(90);
        assertThat(RouteSafety.score(1000, 0, 0, 3)).isZero();
    }

    @Test
    void 거리가_0이면_0점() {
        assertThat(RouteSafety.score(0, 5, 0, 0)).isZero();
    }

    @Test
    void 경찰은_1곳_5점_2곳_이상_10점을_더한다() {
        assertThat(RouteSafety.addPolice(50, 0)).isEqualTo(50);
        assertThat(RouteSafety.addPolice(50, 1)).isEqualTo(55);
        assertThat(RouteSafety.addPolice(50, 2)).isEqualTo(60);
        assertThat(RouteSafety.addPolice(50, 5)).isEqualTo(60);
    }

    @Test
    void 경찰을_더해도_100점을_넘지_않는다() {
        assertThat(RouteSafety.addPolice(95, 2)).isEqualTo(100);
        assertThat(RouteSafety.addPolice(100, 1)).isEqualTo(100);
    }
}