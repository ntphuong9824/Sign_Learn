package com.signlearn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestTemplate;
import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Value("${ai.service.timeout:90000}")
    private int timeoutMs;

    /**
     * RestTemplate với timeout dài cho AI service.
     * HuggingFace Spaces cold start có thể mất 30-60s.
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .connectTimeout(Duration.ofSeconds(30))
                .readTimeout(Duration.ofMillis(timeoutMs))
                .additionalMessageConverters(new MappingJackson2HttpMessageConverter())
                .build();
    }
}