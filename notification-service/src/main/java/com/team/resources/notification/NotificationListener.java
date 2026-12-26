package com.team.resources.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.firestore.Firestore;
import com.team.resources.common.KafkaTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.Map;

@Component
public class NotificationListener {
    private final Firestore db;
    private final ObjectMapper mapper;

    public NotificationListener(Firestore db, ObjectMapper mapper) {
        this.db = db;
        this.mapper = mapper;
    }

    @KafkaListener(topics = {KafkaTopics.ALLOCATION_EVENTS, KafkaTopics.OVERALLOCATION})
    public void on(String json, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) throws Exception {
        var event = mapper.readTree(json);
        String type = topic.equals(KafkaTopics.OVERALLOCATION) ? "SURCHARGE"
                : event.has("percentage") ? "AFFECTATION" : "LIBERATION";
        String resourceId = event.path("resourceId").asText();
        db.collection("notif_notifications").document(event.path("eventId").asText()).set(Map.of(
                "type", type,
                "resourceId", resourceId,
                "message", type + " pour la ressource " + resourceId,
                "payload", json,
                "read", false,
                "createdAt", Instant.now().toString())).get();
    }
}