package com.fittown.backend.chat.kakao;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(KakaoProperties.class)
public class KakaoConfig {

    /** 카카오 로컬(장소 검색) 전용 HTTP 클라이언트 */
    @Bean
    RestClient kakaoRestClient() {
        return client("https://dapi.kakao.com");
    }

    /** 카카오모빌리티(자동차 길찾기) 전용 HTTP 클라이언트 */
    @Bean
    RestClient kakaoNaviRestClient() {
        return client("https://apis-navi.kakaomobility.com");
    }

    private static RestClient client(String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
}