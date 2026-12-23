package com.fittown.backend.chat.kakao;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param restKey application-secret.yml 의 kakao.rest-key (Git에 올리지 않음) */
@ConfigurationProperties(prefix = "kakao")
public record KakaoProperties(String restKey) {
}
