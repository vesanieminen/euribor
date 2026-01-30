package com.example.euribortracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient ecbWebClient() {
        return WebClient.builder()
                .baseUrl("https://data-api.ecb.europa.eu/service")
                .defaultHeader(HttpHeaders.ACCEPT, "text/csv")
                .defaultHeader(HttpHeaders.USER_AGENT, "EuriborTracker/1.0")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
    }
}
