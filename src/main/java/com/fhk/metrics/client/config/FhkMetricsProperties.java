package com.fhk.metrics.client.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "fhk.metrics")
public class FhkMetricsProperties {

    /**
     * 전체 기능 on/off (기본 true)
     */
    private boolean enabled = true;

    /**
     * 서비스 이름 (예: chat, notification)
     * 설정 안 하면 spring.application.name 으로 fallback
     */
    private String serviceName;

    /**
     * 로그를 보낼 Kafka 토픽 이름
     */
    private String topic = "fhk.api.log.v1";

    /**
     * 로그 수집에서 제외할 URL prefix 목록
     * 예: /actuator, /nginx/health, /static, /assets 등
     * 추후 추가
     */
    private List<String> excludePathPrefixes = new ArrayList<>(List.of(
    ));

    /**
     * 시간대 (요청 시각 계산용)
     */
    private String zoneId = "Asia/Seoul";
}
