package com.team.resources.notification;

import com.google.cloud.firestore.Firestore;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final Firestore db;

    public NotificationController(Firestore db) {
        this.db = db;
    }

    @GetMapping
    public List<Map<String, Object>> list() throws Exception {
        return db.collection("notif_notifications").get().get().getDocuments().stream().map(d -> {
            Map<String, Object> m = new HashMap<>(d.getData());
            m.put("id", d.getId());
            return m;
        }).toList();
    }

    @PutMapping("/{id}/read")
    public void read(@PathVariable String id) throws Exception {
        db.collection("notif_notifications").document(id).update("read", true).get();
    }
}