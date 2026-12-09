package com.alextim.resource.provider;

import com.alextim.resource.exception.NotFoundException;
import com.alextim.resource.persistence.entity.StorageType;
import com.alextim.resource.response.StorageResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorageReferenceDataProviderTest {
    private static final String NO_PERMANENT_STORAGE_REFERENCE_DATA_MSG =
            "No storage reference data for type PERMANENT";

    @Test
    void get_shouldReturnStorageReferenceData_whenTypeIsStaging() throws IOException {
        StorageReferenceDataProvider testedInstance = createProvider(
                new ClassPathResource("responses/storage-service-reference-data.json")
        );

        StorageResponse actual = testedInstance.get(StorageType.STAGING);

        assertThat(actual)
                .isEqualTo(new StorageResponse(1, "STAGING", "staging-bucket", "/files"));
    }

    @Test
    void get_shouldReturnStorageReferenceData_whenTypeIsPermanent() throws IOException {
        StorageReferenceDataProvider testedInstance = createProvider(
                new ClassPathResource("responses/storage-service-reference-data.json")
        );

        StorageResponse actual = testedInstance.get(StorageType.PERMANENT);

        assertThat(actual)
                .isEqualTo(new StorageResponse(2, "PERMANENT", "permanent-bucket", "/files"));
    }

    @Test
    void get_shouldThrowException_whenStorageReferenceDataIsMissing() throws IOException {
        ByteArrayResource resource = new ByteArrayResource("{}".getBytes(StandardCharsets.UTF_8));
        StorageReferenceDataProvider testedInstance = createProvider(resource);

        assertThatThrownBy(() -> testedInstance.get(StorageType.PERMANENT))
                .isInstanceOf(NotFoundException.class)
                .hasMessage(NO_PERMANENT_STORAGE_REFERENCE_DATA_MSG);
    }

    private static StorageReferenceDataProvider createProvider(Resource resource) throws IOException {
        return new StorageReferenceDataProvider(new ObjectMapper(), resource);
    }
}
