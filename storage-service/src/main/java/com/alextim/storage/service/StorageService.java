package com.alextim.storage.service;

import com.alextim.storage.persistence.entity.Storage;
import com.alextim.storage.repository.StorageRepository;
import com.alextim.storage.request.StorageRequest;
import com.alextim.storage.service.mapper.StorageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class StorageService {
    private static final int MAX_CSV_STRING_LENGTH = 200;
    private static final String CSV_STRING_IS_TOO_LONG =
            "CSV string is too long: received %d characters, maximum allowed is %d";
    private static final String COMMA = ",";

    private static final String INVALID_ID_MSG =
            "Invalid ID format: '%s'. Only positive integers are allowed";
    private static final String RETRIEVE_STORAGES_MSG = "Retrieved storage configurations";

    private final StorageRepository repository;
    private final StorageMapper storageMapper;

    public Iterable<Storage> getStorages() {
        log.info(RETRIEVE_STORAGES_MSG);
        return repository.findAll();
    }

    @Transactional
    public Integer createStorage(StorageRequest request) {
        Storage saved = repository.save(storageMapper.toDomain(request));
        return saved.getId();
    }

    @Transactional
    public List<Integer> deleteStorages(String ids) {
        int csvLen = StringUtils.length(ids);
        if (csvLen > MAX_CSV_STRING_LENGTH) {
            throw new IllegalArgumentException(String.format(CSV_STRING_IS_TOO_LONG,
                    csvLen,
                    MAX_CSV_STRING_LENGTH));
        }

        List<Integer> validIds = new ArrayList<>();
        for (String id : ids.split(COMMA)) {
            if (!StringUtils.isNumeric(id)) {
                throw new IllegalArgumentException(String.format(INVALID_ID_MSG, id));
            }
            validIds.add(Integer.valueOf(id));
        }
        List<Integer> storageIds = repository.findExistingIds(validIds);
        if (!storageIds.isEmpty()) {
            repository.deleteAllById(storageIds);
        }

        return storageIds;
    }
}
