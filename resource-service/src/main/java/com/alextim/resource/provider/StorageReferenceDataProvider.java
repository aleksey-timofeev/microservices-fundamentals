package com.alextim.resource.provider;

import com.alextim.resource.exception.NotFoundException;
import com.alextim.resource.persistence.entity.StorageType;
import com.alextim.resource.response.StorageResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import static java.util.Objects.isNull;

@Component
public class StorageReferenceDataProvider {
    private static final String NO_STORAGE_REFERENCE_DATA_FOR_TYPE_MSG = "No storage reference data for type %s";

    private final Map<StorageType, StorageResponse> stubs;

    public StorageReferenceDataProvider(
            ObjectMapper objectMapper,
            @Value("classpath:responses/storage-service-reference-data.json") Resource resource
    ) throws IOException {
        try (InputStream dataStream = resource.getInputStream()) {
            this.stubs = objectMapper.readValue(
                    dataStream,
                    new TypeReference<>() {}
            );
        }
    }

    public StorageResponse get(StorageType storageType) {
        StorageResponse storage = stubs.get(storageType);

        if (isNull(storage)) {
            throw new NotFoundException(
                    String.format(NO_STORAGE_REFERENCE_DATA_FOR_TYPE_MSG, storageType.name()));
        }

        return storage;
    }
}