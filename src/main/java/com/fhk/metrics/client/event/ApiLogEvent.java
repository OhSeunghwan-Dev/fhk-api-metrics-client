package com.fhk.metrics.client.event;

import java.time.LocalDateTime;

public record ApiLogEvent(
        String eventId,
        String serviceName,
        LocalDateTime requestedAt,
        String httpMethod,
        String path,
        int status,
        long latencyMillis,
        Long memberId,
        String clientIp,
        String userAgent,
        String traceId
) {}
