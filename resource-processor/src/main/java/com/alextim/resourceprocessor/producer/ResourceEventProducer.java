package com.alextim.resourceprocessor.producer;

public interface ResourceEventProducer {
    void produce(Integer resourceId);
}