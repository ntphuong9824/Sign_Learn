package com.signlearn.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestTemplateConfig {

    @Value("${ai.service.timeout:90000}")
    private int timeoutMs;

    /**
     * RestTemplate với timeout dài cho AI service.
     * HuggingFace Spaces cold start có thể mất 30-60s.
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(30000);
        requestFactory.setReadTimeout(timeoutMs);

        return new RestTemplate(requestFactory);
    }
}