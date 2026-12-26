package com.team.resources.resource.infrastructure.firestore;

import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.team.resources.resource.domain.Period;
import com.team.resources.resource.domain.Reservation;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.team.resources.resource.infrastructure.firestore.Futures.await;

@Repository
public class ReservationRepository {

    private final Firestore db;

    public ReservationRepository(Firestore db) {
        this.db = db;
    }

    /** RG5 : vérification et écriture dans la même transaction. Vide si conflit. */
    public Optional<Reservation> reserveIfFree(String equipmentId, String taskId, Period period) {
        return await(db.runTransaction(tx -> {
            var equipment = db.collection("res_resources").document(equipmentId);
            // Lire puis modifier l'équipement force le conflit entre deux réservations simultanées
            tx.get(equipment).get();
            var existing = tx.get(db.collection("res_reservations")
                    .whereEqualTo("equipmentId", equipmentId)).get().getDocuments();

            boolean conflict = existing.stream()
                    .map(this::toReservation)
                    .anyMatch(r -> period.overlaps(new Period(r.startDate(), r.endDate())));
            if (conflict) {
                return Optional.<Reservation>empty();
            }

            var ref = db.collection("res_reservations").document();
            tx.set(ref, Map.of(
                    "equipmentId", equipmentId,
                    "taskId", taskId,
                    "startDate", period.from().toString(),
                    "endDate", period.to().toString()));
            tx.update(equipment, "lastReservationAt", Instant.now().toString());
            return Optional.of(new Reservation(ref.getId(), equipmentId, taskId, period.from(), period.to()));
        }));
    }

    public List<Reservation> findByEquipment(String equipmentId) {
        return await(db.collection("res_reservations").whereEqualTo("equipmentId", equipmentId).get())
                .getDocuments().stream().map(this::toReservation).toList();
    }

    private Reservation toReservation(DocumentSnapshot d) {
        return new Reservation(d.getId(), d.getString("equipmentId"), d.getString("taskId"),
                LocalDate.parse(d.getString("startDate")), LocalDate.parse(d.getString("endDate")));
    }
}
