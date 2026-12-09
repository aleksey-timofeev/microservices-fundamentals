package com.alextim.resourceprocessor.producer;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RabbitResourceUploadSuccessProducer implements ResourceEventProducer {
    private static final String BINDING_NAME = "resourceUploaded-out-0";

    private final StreamBridge streamBridge;

    @Override
    public void produce(Integer resourceId) {
        if (!streamBridge.send(BINDING_NAME, resourceId)) {
            throw new IllegalStateException(
                    "Failed to publish resource-processed event: " + resourceId
            );
        }
    }
}
