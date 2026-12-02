package com.alextim.resource.service.messaging.consumer;

import com.alextim.resource.service.ResourceService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.function.Consumer;

@Configuration
public class ResourceUploadSuccessConsumer {
    @Bean
    public Consumer<Integer> resourceProcessed(ResourceService service) {
        return service::moveToPermanent;
    }
}
