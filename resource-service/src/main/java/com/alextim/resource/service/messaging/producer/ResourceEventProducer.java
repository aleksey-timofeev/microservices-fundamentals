package com.alextim.resource.service.messaging.producer;

public interface ResourceEventProducer {
    void produce(Integer resourceId);
}
