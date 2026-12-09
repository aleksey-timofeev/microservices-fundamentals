package com.alextim.storage.service.mapper;

import com.alextim.storage.persistence.entity.Storage;
import com.alextim.storage.request.StorageRequest;
import com.alextim.storage.response.StorageResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

import static org.mapstruct.InjectionStrategy.CONSTRUCTOR;

@Mapper(componentModel = "spring",
        injectionStrategy = CONSTRUCTOR)
public interface StorageMapper {
    @Mapping(target = "id", ignore = true)
    Storage toDomain(StorageRequest request);

    List<StorageResponse> toResponses(Iterable<Storage> storages);
}
