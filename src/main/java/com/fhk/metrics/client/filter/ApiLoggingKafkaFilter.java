package com.fhk.metrics.client.filter;

import com.fhk.metrics.client.config.FhkMetricsProperties;
import com.fhk.metrics.client.event.ApiLogEvent;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class ApiLoggingKafkaFilter extends OncePerRequestFilter {

    private final KafkaTemplate<String, ApiLogEvent> kafkaTemplate;

    private final FhkMetricsProperties metricsProperties;

    private final String applicationName; // 기본 = spring.application.name fallback

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        long start = System.currentTimeMillis();

        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsed = System.currentTimeMillis() - start;

            String path = request.getRequestURI();

            if (shouldSkip(path)) {
                return;
            }

            ZoneId zone = ZoneId.of(metricsProperties.getZoneId());
            LocalDateTime now = LocalDateTime.now(zone);

            String serviceName = resolveServiceName();
            Long memberId = resolveMemberId();
            String clientIp = resolveClientIp(request);
            String userAgent = request.getHeader("User-Agent");
            String traceId = MDC.get("traceId");

            ApiLogEvent event = new ApiLogEvent(
                    UUID.randomUUID().toString(),
                    serviceName,
                    now,
                    request.getMethod(),
                    path,
                    response.getStatus(),
                    elapsed,
                    memberId,
                    clientIp,
                    userAgent,
                    traceId
            );

            try {
                kafkaTemplate.send(metricsProperties.getTopic(), event.path(), event);
            } catch (Exception e) {
                // 메트릭 실패로 본 요청까지 깨지지 않도록 경고만 남기고 무시
                log.warn("Failed to send ApiLogEvent to Kafka", e);
            }
        }
    }

    private boolean shouldSkip(String path) {

        if (metricsProperties.getExcludePathPrefixes() == null) {
            return false;
        }

        return metricsProperties.getExcludePathPrefixes().stream()
                .anyMatch(path::startsWith);
    }

    private String resolveServiceName() {

        if (metricsProperties.getServiceName() != null && !metricsProperties.getServiceName().isBlank()) {
            return metricsProperties.getServiceName();
        }

        return applicationName != null ? applicationName : "unknown";
    }

    private Long resolveMemberId() {
        // FhkUserPrincipal 을 모르더라도, principal.getName() 이 숫자면 Long으로 파싱
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) {
                return null;
            }

            String name = auth.getName();

            if (name == null) {
                return null;
            }

            return Long.parseLong(name);
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {

        String forwarded = request.getHeader("X-Forwarded-For");

        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}
