package com.alextim.resource.client;

import com.alextim.configuration.StorageClientTestConfiguration;
import com.alextim.resource.exception.NotFoundException;
import com.alextim.resource.persistence.entity.StorageType;
import com.alextim.resource.provider.StorageReferenceDataProvider;
import com.alextim.resource.response.StorageResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest(
        classes = StorageClientTestConfiguration.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("storage-client-it")
class StorageClientIT {
    private static final String STORAGE_SERVICE_URL = "http://storage-service.test/storages";
    private static final StorageResponse STAGING_STORAGE =
            new StorageResponse(101, "STAGING", "test-staging-bucket", "test-files");
    private static final String MISSING_PERMANENT_STORAGE_MSG =
            "No storage reference data for type PERMANENT";

    @Autowired
    private StorageClient storageClient;

    @Autowired
    private StorageReferenceDataProvider storageReferenceDataProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MockRestServiceServer mockServer;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetCircuitBreakerAndMockServer() {
        circuitBreakerRegistry.circuitBreaker("storageService").reset();
        mockServer.reset();
    }

    @Test
    void getStorageByType_shouldUseStorageService_whenServiceIsAvailable() throws JsonProcessingException {
        expectStorages(STAGING_STORAGE, new StorageResponse(102, "PERMANENT", "test-permanent-bucket", "test-files"));

        StorageResponse actual = storageClient.getStorageByType(StorageType.STAGING);

        assertThat(actual).isEqualTo(STAGING_STORAGE);
        mockServer.verify();
    }

    @Test
    void getStorageByType_shouldUseFallback_whenStorageServiceFails() {
        StorageResponse expected = storageReferenceDataProvider.get(StorageType.PERMANENT);
        mockServer.expect(once(), requestTo(STORAGE_SERVICE_URL))
                .andExpect(method(GET))
                .andRespond(withServerError());

        StorageResponse actual = storageClient.getStorageByType(StorageType.PERMANENT);

        assertThat(actual).isEqualTo(expected);
        assertThat(circuitBreakerRegistry.circuitBreaker("storageService").getState())
                .isEqualTo(CircuitBreaker.State.OPEN);
        mockServer.verify();
    }

    @Test
    void getStorageByType_shouldUseFallbackWithoutHttpCall_whenCircuitBreakerIsOpen() {
        StorageResponse expected = storageReferenceDataProvider.get(StorageType.PERMANENT);
        circuitBreakerRegistry.circuitBreaker("storageService").transitionToOpenState();

        StorageResponse actual = storageClient.getStorageByType(StorageType.PERMANENT);

        assertThat(actual).isEqualTo(expected);
        assertThat(circuitBreakerRegistry.circuitBreaker("storageService").getState())
                .isEqualTo(CircuitBreaker.State.OPEN);
        mockServer.verify();
    }

    @Test
    void getStorageByType_shouldThrowNotFound_whenRequestedTypeIsMissing()
            throws JsonProcessingException {
        mockServer.expect(requestTo(STORAGE_SERVICE_URL))
                .andExpect(method(GET))
                .andRespond(withSuccess(objectMapper.writeValueAsString(List.of(STAGING_STORAGE)),
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> storageClient.getStorageByType(StorageType.PERMANENT))
                .isInstanceOf(NotFoundException.class)
                .hasMessage(MISSING_PERMANENT_STORAGE_MSG);
        mockServer.verify();
    }

    private void expectStorages(StorageResponse... storages) throws JsonProcessingException {
        mockServer.expect(requestTo(STORAGE_SERVICE_URL))
                .andExpect(method(GET))
                .andRespond(withSuccess(objectMapper.writeValueAsString(List.of(storages)), MediaType.APPLICATION_JSON));
    }
}
