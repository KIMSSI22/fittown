package com.fittown.backend.route.tmap;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(TmapProperties.class)
public class TmapConfig {

    /**
     * TMAP 전용 HTTP 클라이언트. 응답이 늦으면 오래 기다리지 않고 실패 처리한다.
     * Spring Boot 4는 RestClient.Builder 빈을 기본으로 만들어 주지 않아서 직접 만든다.
     */
    @Bean
    RestClient tmapRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder()
                .baseUrl("https://apis.openapi.sk.com")
                .requestFactory(factory)
                .build();
    }
}