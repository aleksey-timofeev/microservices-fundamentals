package com.alextim.resource.service;

import com.alextim.resource.client.SongClient;
import com.alextim.resource.client.StorageClient;
import com.alextim.resource.event.ResourceUploadedEvent;
import com.alextim.resource.exception.NotFoundException;
import com.alextim.resource.persistence.entity.Resource;
import com.alextim.resource.persistence.s3.ResourceStorage;
import com.alextim.resource.repository.ResourceRepository;
import com.alextim.resource.response.StorageResponse;
import io.awspring.cloud.s3.S3Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static com.alextim.resource.persistence.entity.StorageType.PERMANENT;
import static com.alextim.resource.persistence.entity.StorageType.STAGING;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class ResourceService {
    private static final String INVALID_MEDIA_TYPE_MSG =
            "Invalid file format: %s. Only MP3 files are allowed";

    private static final String CAN_NOT_FIND_RESOURCE_BY_ID_MSG = "Resource with ID=%s not found";
    private static final int MAX_CSV_STRING_LENGTH = 200;
    private static final String CSV_STRING_IS_TOO_LONG =
            "CSV string is too long: received %d characters, maximum allowed is %d";
    private static final String COMMA = ",";

    private static final String INVALID_ID_MSG =
            "Invalid ID format: '%s'. Only positive integers are allowed";
    private static final String MP3_CONTENT_TYPE = "audio/mpeg";

    private final SongClient songClient;
    private final StorageClient storageClient;

    private final ResourceRepository repository;
    private final ResourceStorage storage;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public Integer uploadResource(byte[] file, String contentType) {
        if (!MP3_CONTENT_TYPE.equals(contentType)) {
            throw new IllegalArgumentException(String.format(INVALID_MEDIA_TYPE_MSG, contentType));
        }

        StorageResponse response = storageClient.getStorageByType(STAGING);

        String bucket = response.bucket();
        String path = response.path();
        S3Resource s3Resource = storage.upload(bucket, path, file);

        Resource saved = repository.save(Resource.builder()
                .bucket(bucket)
                .objectKey(s3Resource.getLocation().getObject())
                .state(STAGING)
                .build());

        Integer resourceId = saved.getId();
        applicationEventPublisher.publishEvent(ResourceUploadedEvent.builder()
                .resourceId(resourceId)
                .build());

        log.info("Uploaded resource: resourceId={}", resourceId);
        return resourceId;
    }

    public byte[] getResource(Integer id) {
        Resource resource = repository.findById(id).orElseThrow(() ->
                new NotFoundException(String.format(CAN_NOT_FIND_RESOURCE_BY_ID_MSG, id)));
        return storage.download(resource.getBucket(), resource.getObjectKey());
    }

    @Transactional
    public void moveToPermanent(Integer id) {
        Resource resource = repository.findById(id).orElseThrow(() ->
                new NotFoundException(String.format(CAN_NOT_FIND_RESOURCE_BY_ID_MSG, id)));
        if (resource.getState() == PERMANENT) {
            return;
        }

        String sourceBucket = resource.getBucket();
        String sourceObjectKey = resource.getObjectKey();
        byte[] file = storage.download(sourceBucket, sourceObjectKey);
        StorageResponse permanentStorage = storageClient.getStorageByType(PERMANENT);

        S3Resource uploadedResource = storage.upload(permanentStorage.bucket(), permanentStorage.path(), file);

        resource.setBucket(permanentStorage.bucket());
        resource.setObjectKey(uploadedResource.getLocation().getObject());
        resource.setState(PERMANENT);
        repository.save(resource);

        storage.delete(sourceBucket, sourceObjectKey);
    }

    @Transactional
    public List<Integer> deleteResources(String ids) {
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
        List<Integer> resourceIds = repository.findExistingIds(validIds);
        if (!resourceIds.isEmpty()) {
            Iterable<Resource> resources = repository.findAllById(resourceIds);
            resources.forEach(resource -> storage.delete(resource.getBucket(), resource.getObjectKey()));
            songClient.deleteSongMetadata(resourceIds);
            repository.deleteAllById(resourceIds);
        }

        return resourceIds;
    }
}
