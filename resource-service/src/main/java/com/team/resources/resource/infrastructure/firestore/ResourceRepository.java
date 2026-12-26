package com.team.resources.resource.infrastructure.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.team.resources.resource.domain.*;
import org.springframework.stereotype.Repository;

import java.util.*;

import static com.team.resources.resource.infrastructure.firestore.Futures.await;

@Repository
public class ResourceRepository {

    private final Firestore db;

    public ResourceRepository(Firestore db) {
        this.db = db;
    }

    public String newId() {
        return db.collection("res_resources").document().getId();
    }

    public void save(Resource r) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", r.name());
        data.put("type", r.type().name());
        data.put("status", r.status().name());
        data.put("unitCost", r.unitCost());
        data.put("capacityHoursPerDay", r.capacityHoursPerDay());
        data.put("location", r.location());
        data.put("state", r.state());
        data.put("skills", r.skills().stream()
                .map(s -> Map.of("name", s.name(), "level", s.level().name()))
                .toList());
        // Champ dupliqué pour la recherche par compétence (UC7)
        List<String> keys = new ArrayList<>();
        for (Skill s : r.skills()) {
            String name = s.name().toLowerCase(Locale.ROOT);
            keys.add(name);
            keys.add(name + ":" + s.level().name());
        }
        data.put("skillKeys", keys);
        await(db.collection("res_resources").document(r.id()).set(data));
    }

    public Optional<Resource> findById(String id) {
        DocumentSnapshot d = await(db.collection("res_resources").document(id).get());
        return d.exists() ? Optional.of(toResource(d)) : Optional.empty();
    }

    public List<Resource> findAll() {
        return query(db.collection("res_resources"));
    }

    public List<Resource> findBySkillKey(String key) {
        return query(db.collection("res_resources").whereArrayContains("skillKeys", key));
    }

    private List<Resource> query(Query q) {
        return await(q.get()).getDocuments().stream().map(this::toResource).toList();
    }

    @SuppressWarnings("unchecked")
    private Resource toResource(DocumentSnapshot d) {
        List<Map<String, String>> raw = (List<Map<String, String>>) d.get("skills");
        List<Skill> skills = raw == null ? List.of() : raw.stream()
                .map(m -> new Skill(m.get("name"), SkillLevel.valueOf(m.get("level"))))
                .toList();
        return new Resource(d.getId(), d.getString("name"),
                ResourceType.valueOf(d.getString("type")),
                ResourceStatus.valueOf(d.getString("status")),
                d.getDouble("unitCost"), d.getDouble("capacityHoursPerDay"),
                skills, d.getString("location"), d.getString("state"));
    }
}
