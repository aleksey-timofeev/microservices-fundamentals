package com.alextim.storage.service.mapper;

import com.alextim.storage.persistence.entity.Storage;
import com.alextim.storage.request.StorageRequest;
import com.alextim.storage.response.StorageResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StorageMapperTest {
    private static final Integer STORAGE_ID = 1;
    private static final String STORAGE_TYPE = "PERMANENT";
    private static final String BUCKET = "bucket_name";
    private static final String PATH = "/files";

    private final StorageMapper testedInstance = Mappers.getMapper(StorageMapper.class);

    @Test
    void toDomain_shouldMapStorageRequestToStorage() {
        Storage actualStorage = testedInstance.toDomain(createStorageRequest());

        assertThat(actualStorage)
                .usingRecursiveComparison()
                .isEqualTo(createStorage(null));
    }

    @Test
    void toResponses_shouldMapStoragesToStorageResponses() {
        List<StorageResponse> actualResponses = testedInstance.toResponses(List.of(createStorage(STORAGE_ID)));

        assertThat(actualResponses)
                .usingRecursiveComparison()
                .isEqualTo(List.of(createStorageResponse()));
    }

    private static StorageRequest createStorageRequest() {
        StorageRequest request = new StorageRequest();

        request.setStorageType(STORAGE_TYPE);
        request.setBucket(BUCKET);
        request.setPath(PATH);

        return request;
    }

    private static Storage createStorage(Integer id) {
        Storage storage = new Storage();

        storage.setId(id);
        storage.setStorageType(STORAGE_TYPE);
        storage.setBucket(BUCKET);
        storage.setPath(PATH);

        return storage;
    }

    private static StorageResponse createStorageResponse() {
        return new StorageResponse(STORAGE_ID, STORAGE_TYPE, BUCKET, PATH);
    }
}
