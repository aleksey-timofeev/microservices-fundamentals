package com.alextim.resourceprocessor.configuration;

import com.alextim.resourceprocessor.factory.RestClientFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(SongApiClientProperties.class)
public class SongClientConfig {
    @Bean
    public RestClient songRestClient(
            RestClient.Builder builder,
            RestClientFactory restClientFactory,
            SongApiClientProperties properties
    ) {
        return restClientFactory.create(
                builder,
                properties.getBaseUrl(),
                properties.getTimeouts()
        );
    }
}
