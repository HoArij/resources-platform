package com.team.resources.resource.infrastructure.firestore;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;
import com.team.resources.resource.domain.Availability;
import com.team.resources.resource.domain.AvailabilityType;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.team.resources.resource.infrastructure.firestore.Futures.await;

@Repository
public class AvailabilityRepository {

    private final Firestore db;

    public AvailabilityRepository(Firestore db) {
        this.db = db;
    }

    private CollectionReference collection(String resourceId) {
        return db.collection("res_resources").document(resourceId).collection("availabilities");
    }

    public Availability save(String resourceId, Availability a) {
        var ref = collection(resourceId).document();
        await(ref.set(Map.of(
                "startDate", a.startDate().toString(),
                "endDate", a.endDate().toString(),
                "type", a.type().name())));
        return new Availability(ref.getId(), a.startDate(), a.endDate(), a.type());
    }

    public List<Availability> findByResource(String resourceId) {
        return await(collection(resourceId).get()).getDocuments().stream()
                .map(d -> new Availability(d.getId(),
                        LocalDate.parse(d.getString("startDate")),
                        LocalDate.parse(d.getString("endDate")),
                        AvailabilityType.valueOf(d.getString("type"))))
                .toList();
    }
}
