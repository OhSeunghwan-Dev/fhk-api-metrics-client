package com.fhk.metrics.client.autoconfig;

import com.fhk.metrics.client.config.FhkMetricsProperties;
import com.fhk.metrics.client.event.ApiLogEvent;
import com.fhk.metrics.client.filter.ApiLoggingKafkaFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
@EnableConfigurationProperties(FhkMetricsProperties.class)
@ConditionalOnClass({KafkaTemplate.class, ApiLogEvent.class})
@ConditionalOnProperty(prefix = "fhk.metrics", name= "enabled", havingValue = "true", matchIfMissing = true)
public class FhkMetricsAutoConfiguration implements EnvironmentAware {

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    /**
     * @ConditionalOnBean(KafkaTemplate.class) 덕분에
     * 서비스 쪽에서 Kafka 설정이 안 되어 있으면 필터 자체가 생성되지 않아서 깨끗하게 빠짐.
     */
    @Bean
    @ConditionalOnBean(KafkaTemplate.class)  // KafkaTemplate 이 있을 때만 필터 생성
    @ConditionalOnMissingBean(ApiLoggingKafkaFilter.class)
    public ApiLoggingKafkaFilter apiLoggingKafkaFilter( ObjectProvider<KafkaTemplate<String, ApiLogEvent>> kafkaTemplateProvider, FhkMetricsProperties properties) {

        KafkaTemplate<String, ApiLogEvent> kafkaTemplate = kafkaTemplateProvider.getIfAvailable();

        if (kafkaTemplate == null) {
            // generic KafkaTemplate<Object, Object> 도 받아볼 수 있음
            @SuppressWarnings("unchecked")
            KafkaTemplate<String, ApiLogEvent> raw = (KafkaTemplate<String, ApiLogEvent>) (KafkaTemplate<?, ?>) kafkaTemplateProvider.getIfUnique();
            kafkaTemplate = raw;
        }

        String appName = environment.getProperty("spring.application.name");

        return new ApiLoggingKafkaFilter(kafkaTemplate, properties, appName);
    }
}
