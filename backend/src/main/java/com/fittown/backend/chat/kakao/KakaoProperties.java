package com.fittown.backend.chat.kakao;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param restKey application-secret.yml 의 kakao.rest-key (Git에 올리지 않음) */
@ConfigurationProperties(prefix = "kakao")
public record KakaoProperties(String restKey) {

    /** 카카오 API를 부를 때 넣는 Authorization 헤더 값 */
    String authorization() {
        if (restKey == null || restKey.isBlank() || restKey.startsWith("여기에")) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR, "카카오 REST 키가 설정되지 않았습니다");
        }
        return "KakaoAK " + restKey;
    }
}