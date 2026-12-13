package com.fittown.backend.route.tmap;

import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

/**
 * 오늘 TMAP을 몇 번 불렀는지 센다. 날짜가 바뀌면(한국 시간 자정) 0부터 다시 센다.
 * 메모리에만 저장하므로 서버를 다시 켜면 0이 된다. (프로젝트 규모에서는 충분)
 */
@Component
public class TmapUsageCounter {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final int dailyLimit;
    private LocalDate date = LocalDate.now(KST);
    private int count = 0;

    public TmapUsageCounter(TmapProperties properties) {
        this.dailyLimit = properties.dailyLimit();
    }

    /** 한도 안이면 1 늘리고 true, 한도를 넘었으면 false */
    public synchronized boolean tryAcquire() {
        resetIfNewDay();
        if (count >= dailyLimit) {
            return false;
        }
        count++;
        return true;
    }

    /** 오늘 남은 호출 수. 위치 분석에서 한도에 가까우면 직선거리로 대체할 때 쓴다. */
    public synchronized int remaining() {
        resetIfNewDay();
        return dailyLimit - count;
    }

    private void resetIfNewDay() {
        LocalDate today = LocalDate.now(KST);
        if (!today.equals(date)) {
            date = today;
            count = 0;
        }
    }
}