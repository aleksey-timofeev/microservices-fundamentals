package com.alextim.resource.persistence.s3;

import com.alextim.resource.exception.ResourceStorageException;
import io.awspring.cloud.s3.S3Resource;
import io.awspring.cloud.s3.S3Template;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

@Component
public class ResourceStorage {
    private static final String KEY_FORMAT = "%s/%s";
    private static final String CAN_NOT_DOWNLOAD_RESOURCE_MSG =
            "Resource with Location=%s cannot be downloaded";

    private final S3Template s3Template;

    public ResourceStorage(S3Template s3Template) {
        this.s3Template = s3Template;
    }

    public S3Resource upload(String bucket, String path, byte[] data) {
        String objectKey = String.format(KEY_FORMAT,
                path,
                UUID.randomUUID());

        return s3Template.upload(bucket,
                objectKey,
                new ByteArrayInputStream(data));
    }

    public byte[] download(String bucket, String objectKey) {
        try {
            return s3Template.download(bucket, objectKey)
                    .getContentAsByteArray();
        } catch (IOException e) {
            throw new ResourceStorageException(String.format(CAN_NOT_DOWNLOAD_RESOURCE_MSG, objectKey));
        }
    }

    public void delete(String bucket, String objectKey) {
        s3Template.deleteObject(bucket, objectKey);
    }
}
