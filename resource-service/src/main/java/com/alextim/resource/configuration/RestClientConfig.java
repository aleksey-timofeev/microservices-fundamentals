package com.alextim.resource.configuration;

import com.alextim.resource.factory.RestClientFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({
        SongApiClientProperties.class,
        StorageApiClientProperties.class
})
public class RestClientConfig {
    @Bean
    public RestClientFactory restClientFactory() {
        return new RestClientFactory();
    }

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

    @Bean
    public RestClient storageRestClient(
            RestClient.Builder builder,
            RestClientFactory restClientFactory,
            StorageApiClientProperties properties,
            ClientHttpRequestInterceptor storageServiceOAuth2Interceptor
    ) {
        return restClientFactory.create(
                builder.clone().requestInterceptor(storageServiceOAuth2Interceptor),
                properties.getBaseUrl(),
                properties.getTimeouts()
        );
    }
}
