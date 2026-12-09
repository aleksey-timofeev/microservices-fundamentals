package com.alextim.storage.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StorageRequest {
    @NotBlank
    private String storageType;

    @NotBlank
    private String bucket;

    @NotBlank
    private String path;
}
