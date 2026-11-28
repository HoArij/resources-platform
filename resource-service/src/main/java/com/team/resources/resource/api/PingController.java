package com.team.resources.resource.api;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.team.resources.common.KafkaTopics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class PingController {

    private final Firestore firestore;
    private final KafkaTemplate<String, String> kafka;

    public PingController(Firestore firestore, KafkaTemplate<String, String> kafka) {
        this.firestore = firestore;
        this.kafka = kafka;
    }

    @GetMapping("/ping-db")
    public Map<String, Object> pingDb() throws Exception {
        DocumentReference ref = firestore.collection("ping").document("test");
        ref.set(Map.of("message", "hello", "at", Instant.now().toString())).get();
        return ref.get().get().getData();
    }

    @GetMapping("/ping-kafka")
    public Map<String, String> pingKafka() {
        kafka.send(KafkaTopics.RESOURCE_EVENTS, "ping", "hello from resource-service");
        return Map.of("status", "sent");
    }
}