
package com.nishtha.incident_management.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient ollamaRestClient(RestClient.Builder builder) {
        return builder
                .baseUrl("http://localhost:11434")
                .build();
    }
}
