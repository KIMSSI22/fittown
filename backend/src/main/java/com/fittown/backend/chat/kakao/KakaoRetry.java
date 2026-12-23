package com.fittown.backend.chat.kakao;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;

/** 질문 하나에 카카오를 여러 번 부르므로 잠깐의 실패는 한 번 더 시도한다 */
final class KakaoRetry {

    private static final Logger log = LoggerFactory.getLogger(KakaoRetry.class);

    private KakaoRetry() {
    }

    static <T> T call(Supplier<T> request, String failMessage) {
        try {
            return request.get();
        } catch (RestClientException e) {
            try {
                return request.get();
            } catch (RestClientException retry) {
                log.warn("카카오 호출 실패: {}", retry.getClass().getSimpleName());
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, failMessage);
            }
        }
    }
}