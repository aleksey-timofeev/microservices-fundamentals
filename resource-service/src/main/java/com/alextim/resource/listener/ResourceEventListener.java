package com.alextim.resource.listener;

import com.alextim.resource.event.ResourceUploadedEvent;
import com.alextim.resource.service.messaging.producer.ResourceEventProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

@Component
@RequiredArgsConstructor
public class ResourceEventListener {
    private final ResourceEventProducer producer;

    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void onApplicationEvent(ResourceUploadedEvent event) {
        producer.produce(event.getResourceId());
    }

}
