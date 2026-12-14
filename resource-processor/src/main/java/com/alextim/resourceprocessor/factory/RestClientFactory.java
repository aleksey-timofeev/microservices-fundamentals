package com.alextim.resourceprocessor.factory;

import com.alextim.resourceprocessor.configuration.TimeoutProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Component
public class RestClientFactory {
    public RestClient create(RestClient.Builder builder, String baseUrl, TimeoutProperties timeouts) {
        var factory = new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(timeouts.getConnectTimeout());
        factory.setReadTimeout(timeouts.getReadTimeout() * 1000);

        return builder.clone()
                .baseUrl(baseUrl)
                .defaultHeader(CONTENT_TYPE, APPLICATION_JSON_VALUE)
                .requestFactory(factory)
                .build();
    }
}