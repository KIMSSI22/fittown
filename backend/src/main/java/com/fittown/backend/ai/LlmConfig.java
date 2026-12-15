package com.fittown.backend.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * llm.enabled=true일 때만 Claude 클라이언트를 만든다. (false면 FakeAiService 사용)
 * GMS 프록시를 거쳐 호출하므로 baseUrl을 GMS 주소로 바꾼다.
 */
@Configuration
@ConditionalOnProperty(name = "llm.enabled", havingValue = "true")
public class LlmConfig {

    @Bean
    public AnthropicClient anthropicClient(
            @Value("${llm.api-key}") String apiKey,
            @Value("${llm.base-url}") String baseUrl,
            @Value("${llm.timeout-seconds:60}") long timeoutSeconds) {
        return AnthropicOkHttpClient.builder()
                .putHeader("x-api-key", apiKey) // GMS는 x-api-key 헤더만 받는다 (.apiKey()는 Authorization: Bearer로 보내서 401)
                .baseUrl(baseUrl)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .maxRetries(1) // 실패 시 1번만 다시 시도 (화면이 너무 오래 기다리지 않게)
                .build();
    }
}