package com.fittown.backend.ai;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 한 사람이 하루에 AI를 쓸 수 있는 횟수를 제한한다 (크레딧 보호). 한국 시간 자정에 다시 0부터 센다.
 * 메모리에만 저장하므로 서버를 다시 켜면 0이 된다.
 */
@Component
public class AiUsageLimiter {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final int dailyLimit;
    private final Map<Long, Integer> counts = new HashMap<>();
    private LocalDate date = LocalDate.now(KST);

    public AiUsageLimiter(@Value("${llm.daily-limit-per-user:30}") int dailyLimit) {
        this.dailyLimit = dailyLimit;
    }

    /** AI를 부르기 직전에 호출한다. 한도를 넘었으면 429. 관리자는 세지 않는다 */
    public synchronized void use(long userId, boolean admin) {
        if (admin) {
            return;
        }
        LocalDate today = LocalDate.now(KST);
        if (!today.equals(date)) {
            date = today;
            counts.clear();
        }
        int used = counts.getOrDefault(userId, 0);
        if (used >= dailyLimit) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS,
                    "오늘 AI 사용 횟수(" + dailyLimit + "번)를 모두 썼어요. 내일 다시 이용해 주세요");
        }
        counts.put(userId, used + 1);
    }
}