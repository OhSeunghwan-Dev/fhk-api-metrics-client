package com.fhk.metrics.client.filter;

import com.fhk.metrics.client.config.FhkMetricsProperties;
import com.fhk.metrics.client.event.ApiLogEvent;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class ApiLoggingKafkaFilterTest {

    /**
     * 필터가 요청을 정상적으로 통과시키고
     * shouldSkip() 에 안 걸리면
     * KafkaTemplate.send(...) 가 한 번 호출되는지
     */
    @Test
    void sendsEventToKafkaOnce() throws Exception {
        // given
        KafkaTemplate<String, ApiLogEvent> kafkaTemplate = Mockito.mock(KafkaTemplate.class);
        FhkMetricsProperties props = new FhkMetricsProperties();
        props.setServiceName("test-service");
        props.setTopic("fhk.api.log.v1");

        ApiLoggingKafkaFilter filter = new ApiLoggingKafkaFilter(
                kafkaTemplate,
                props,
                "test-service" // applicationName
        );

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test/path");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = (req, res) -> {
            ((HttpServletResponse) res).setStatus(200);
        };

        // when
        filter.doFilter(request, response, chain);

        // then
        Mockito.verify(kafkaTemplate, Mockito.times(1))
                .send(Mockito.eq("fhk.api.log.v1"), Mockito.eq("/test/path"), Mockito.any(ApiLogEvent.class));
    }
}

