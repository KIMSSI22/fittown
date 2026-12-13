package com.fittown.backend.route.tmap;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * application-secret.yml 의 tmap.app-key, application.yml 의 tmap.daily-limit
 *
 * @param appKey     TMAP 앱 키 (Git에 올리지 않음)
 * @param dailyLimit 이 서버가 하루에 TMAP을 부를 수 있는 최대 횟수.
 *                   무료 한도는 하루 1,000건이고 팀원과 같은 키를 쓰므로 여유를 둔다.
 */
@ConfigurationProperties(prefix = "tmap")
public record TmapProperties(String appKey, @DefaultValue("400") int dailyLimit) {
}