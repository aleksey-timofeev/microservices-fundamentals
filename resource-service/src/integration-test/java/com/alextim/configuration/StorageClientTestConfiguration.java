package com.alextim.configuration;

import com.alextim.resource.client.StorageClient;
import com.alextim.resource.provider.StorageReferenceDataProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Import;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@SpringBootConfiguration
@EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class
}, excludeName = {
        "io.awspring.cloud.autoconfigure.s3.S3AutoConfiguration",
        "io.awspring.cloud.autoconfigure.s3.S3CrtAsyncClientAutoConfiguration",
        "io.awspring.cloud.autoconfigure.s3.S3TransferManagerAutoConfiguration"
})
@Import({StorageClient.class, StorageReferenceDataProvider.class})
public class StorageClientTestConfiguration {
    @Bean
    RestClient.Builder storageRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    MockRestServiceServer mockRestServiceServer(RestClient.Builder storageRestClientBuilder) {
        return MockRestServiceServer.bindTo(storageRestClientBuilder).build();
    }

    @Bean
    @DependsOn("mockRestServiceServer")
    RestClient storageRestClient(
            RestClient.Builder storageRestClientBuilder,
            @Value("${storage-service.rest-api.base-url}") String baseUrl
    ) {
        return storageRestClientBuilder.baseUrl(baseUrl).build();
    }

    @Bean
    RetryTemplate storageRetryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();
        retryTemplate.setRetryPolicy(new SimpleRetryPolicy(1));
        return retryTemplate;
    }
}
