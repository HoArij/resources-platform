package com.team.resources.resource.infrastructure.kafka;

import com.team.resources.common.KafkaTopics;
import com.team.resources.common.events.DomainEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ResourceEventPublisher {

    private final KafkaTemplate<String, Object> kafka;

    public ResourceEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    /** Clé = resourceId : l'ordre est conservé pour une même ressource. */
    public void publish(String resourceId, DomainEvent event) {
        kafka.send(KafkaTopics.RESOURCE_EVENTS, resourceId, event);
    }
}
