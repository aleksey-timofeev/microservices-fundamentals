package com.alextim.resource.client;

import com.alextim.resource.exception.NotFoundException;
import com.alextim.resource.persistence.entity.StorageType;
import com.alextim.resource.provider.StorageReferenceDataProvider;
import com.alextim.resource.response.StorageResponse;
import jakarta.annotation.PostConstruct;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class StorageClient {
    private static final String NO_STORAGE_REFERENCE_DATA_FOR_TYPE_MSG = "No storage reference data for type %s";
    private static final String STORAGE_SERVICE_UNAVAILABLE_MSG = "Storage Service unavailable. Using local reference data. Cause: {}";
    private static final String UNEXPECTED_EXCEPTION_MSG = "Unexpected checked storage client exception";

    private final RestClient storageRestClient;
    private final RetryTemplate storageRetryTemplate;
    private final StorageReferenceDataProvider storageReferenceDataProvider;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @PostConstruct
    void registerCircuitBreakerStateTransitionListener() {
        circuitBreakerRegistry.circuitBreaker("storageService")
                .getEventPublisher()
                .onStateTransition(event -> log.info(
                        "Circuit Breaker '{}' state changed: {} -> {}",
                        event.getCircuitBreakerName(),
                        event.getStateTransition().getFromState(),
                        event.getStateTransition().getToState()));
    }

    public List<StorageResponse> getStorages() {
        return storageRetryTemplate.execute(context -> storageRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/storages")
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    @CircuitBreaker(name = "storageService", fallbackMethod = "getStorageFallback")
    public StorageResponse getStorageByType(StorageType type) {
        return getStorages().stream()
                .filter(response -> response.storageType().equals(type.name()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(
                        String.format(NO_STORAGE_REFERENCE_DATA_FOR_TYPE_MSG, type.name())));
    }

    public StorageResponse getStorageFallback(StorageType type, Throwable throwable) {
        if (throwable instanceof CallNotPermittedException
                || throwable instanceof ResourceAccessException
                || throwable instanceof HttpServerErrorException) {
            log.warn(STORAGE_SERVICE_UNAVAILABLE_MSG, throwable.toString());
            return storageReferenceDataProvider.get(type);
        }

        if (throwable instanceof Error error) {
            throw error;
        }

        if (throwable instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }

        throw new IllegalStateException(UNEXPECTED_EXCEPTION_MSG, throwable);
    }
}
