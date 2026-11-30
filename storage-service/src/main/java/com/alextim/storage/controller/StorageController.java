package com.alextim.storage.controller;

import com.alextim.storage.persistence.entity.Storage;
import com.alextim.storage.request.StorageRequest;
import com.alextim.storage.response.IdResponse;
import com.alextim.storage.response.IdsResponse;
import com.alextim.storage.response.StorageResponse;
import com.alextim.storage.service.StorageService;
import com.alextim.storage.service.mapper.StorageMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/storages")
@RequiredArgsConstructor
public class StorageController {
    private final StorageService storageService;
    private final StorageMapper storageMapper;

    @GetMapping
    public List<StorageResponse> getStorages(){
        Iterable<Storage> storages = storageService.getStorages();
        return storageMapper.toResponses(storages);
    }

    @PostMapping
    public ResponseEntity<IdResponse> createStorage(@Valid @RequestBody StorageRequest request) {
        Integer storageId = storageService.createStorage(request);
        return ResponseEntity.ok(
                IdResponse.builder()
                        .id(storageId)
                        .build());
    }

    @DeleteMapping
    public ResponseEntity<IdsResponse> deleteStorages(@RequestParam("id") String ids) {
        List<Integer> storageIds = storageService.deleteStorages(ids);
        return ResponseEntity.ok().body(IdsResponse.builder()
                .ids(storageIds)
                .build());
    }
}
