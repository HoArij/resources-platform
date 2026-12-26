package com.team.resources.allocation.infrastructure;

import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import com.team.resources.allocation.domain.*;
import com.team.resources.common.exception.NotFoundException;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ExecutionException;

@Repository
public class AllocationRepository {

    private final Firestore db;

    public AllocationRepository(Firestore db) {
        this.db = db;
    }

    private static <T> T await(ApiFuture<T> f) {
        try {
            return f.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Erreur Firestore", e.getCause());
        }
    }

    public String newId() {
        return db.collection("alloc_allocations").document().getId();
    }

    /** RG1 et RG6 dans une seule transaction. Retourne la charge ; non écrit si refusé. */
    public double save(Allocation a) {
        return await(db.runTransaction(tx -> {
            var lock = db.collection("alloc_locks").document(a.resourceId());
            tx.get(lock).get();
            List<Allocation> others = tx.get(db.collection("alloc_allocations")
                            .whereEqualTo("resourceId", a.resourceId())).get().getDocuments().stream()
                    .map(this::map)
                    .filter(o -> o.status().equals("ACTIVE") && !o.id().equals(a.id()))
                    .toList();
            double peak = LoadCalculator.peak(others, a.startDate(), a.endDate(), a.percentage());
            if (peak <= 100 || a.validatedOverride()) {
                tx.set(lock, Map.of("at", Instant.now().toString()));
                tx.set(db.collection("alloc_allocations").document(a.id()), data(a));
                tx.set(db.collection("alloc_history").document(), entry(a, "SAVED"));
            }
            return peak;
        }));
    }

    public void release(Allocation a) {
        var batch = db.batch();
        batch.update(db.collection("alloc_allocations").document(a.id()), "status", "RELEASED");
        batch.set(db.collection("alloc_history").document(), entry(a, "RELEASED"));
        await(batch.commit());
    }

    public Allocation get(String id) {
        var d = await(db.collection("alloc_allocations").document(id).get());
        if (!d.exists()) throw new NotFoundException("Allocation introuvable");
        return map(d);
    }

    public List<Allocation> active() {
        return await(db.collection("alloc_allocations").whereEqualTo("status", "ACTIVE").get())
                .getDocuments().stream().map(this::map).toList();
    }

    public List<Map<String, Object>> history(String id) {
        return await(db.collection("alloc_history").whereEqualTo("allocationId", id).get())
                .getDocuments().stream().map(DocumentSnapshot::getData).toList();
    }

    private Map<String, Object> entry(Allocation a, String action) {
        return Map.of("allocationId", a.id(), "action", action, "snapshot", data(a),
                "at", Instant.now().toString());
    }

    private Map<String, Object> data(Allocation a) {
        return Map.of("resourceId", a.resourceId(), "taskId", a.taskId(), "projectId", a.projectId(),
                "startDate", a.startDate().toString(), "endDate", a.endDate().toString(),
                "percentage", a.percentage(), "status", a.status(),
                "validatedOverride", a.validatedOverride());
    }

    private Allocation map(DocumentSnapshot d) {
        return new Allocation(d.getId(), d.getString("resourceId"), d.getString("taskId"),
                d.getString("projectId"), LocalDate.parse(d.getString("startDate")),
                LocalDate.parse(d.getString("endDate")), d.getDouble("percentage"),
                d.getString("status"), Boolean.TRUE.equals(d.getBoolean("validatedOverride")));
    }
}