package com.team.resources.allocation.application;

import com.team.resources.allocation.api.AllocationRequest;
import com.team.resources.allocation.client.ResourceGateway;
import com.team.resources.allocation.domain.*;
import com.team.resources.allocation.infrastructure.AllocationRepository;
import com.team.resources.common.KafkaTopics;
import com.team.resources.common.events.*;
import com.team.resources.common.exception.BusinessException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AllocationService {

    private final AllocationRepository repository;
    private final ResourceGateway resources;
    private final KafkaTemplate<String, Object> kafka;

    public AllocationService(AllocationRepository repository, ResourceGateway resources,
                             KafkaTemplate<String, Object> kafka) {
        this.repository = repository;
        this.resources = resources;
        this.kafka = kafka;
    }

    public Allocation create(AllocationRequest req) {
        return apply(repository.newId(), req);
    }

    public Allocation update(String id, AllocationRequest req) {
        var old = repository.get(id);
        if (!old.status().equals("ACTIVE")) {
            throw new BusinessException("NOT_ACTIVE", "Affectation déjà libérée");
        }
        var updated = apply(id, req);
        if (!old.resourceId().equals(updated.resourceId())) {
            sendReleased(old);
        }
        return updated;
    }

    private Allocation apply(String id, AllocationRequest req) {
        if (req.endDate().isBefore(req.startDate())) {
            throw new BusinessException("INVALID_PERIOD", "Dates incohérentes");
        }
        var r = resources.get(req.resourceId());
        if (!r.type().equals("HUMAN") || !r.status().equals("ACTIVE")) {
            throw new BusinessException("NOT_ALLOCATABLE", "Ressource non affectable");
        }
        if (req.requiredSkills() != null && !req.requiredSkills().stream()
                .allMatch(s -> r.skills().stream().anyMatch(o -> o.name().equalsIgnoreCase(s)))) {
            throw new BusinessException("MISSING_SKILL", "Compétence requise manquante");
        }
        if (!resources.conflicts(r.id(), req.startDate(), req.endDate()).isEmpty()) {
            throw new BusinessException("UNAVAILABLE", "Ressource indisponible");
        }
        var a = new Allocation(id, r.id(), req.taskId(), req.projectId(),
                req.startDate(), req.endDate(), req.percentage(), "ACTIVE", req.explicitValidation());
        double peak = repository.save(a);
        if (peak > 100 && !req.explicitValidation()) {
            throw new BusinessException("OVERALLOCATION",
                    "Capacité dépassée : validez avec explicitValidation=true");
        }
        kafka.send(KafkaTopics.ALLOCATION_EVENTS, r.id(), new ResourceAllocated(
                uuid(), Instant.now(), a.id(), r.id(), a.taskId(), a.projectId(),
                a.startDate(), a.endDate(), a.percentage()));
        if (peak > 100) {
            kafka.send(KafkaTopics.OVERALLOCATION, r.id(), new ResourceOverallocated(
                    uuid(), Instant.now(), r.id(), r.name(),
                    peak * r.capacityHoursPerDay() / 100, r.capacityHoursPerDay(),
                    a.startDate(), a.endDate()));
        }
        return a;
    }

    public void release(String id) {
        var a = repository.get(id);
        if (!a.status().equals("ACTIVE")) return;
        repository.release(a);
        sendReleased(a);
    }

    private void sendReleased(Allocation a) {
        kafka.send(KafkaTopics.ALLOCATION_EVENTS, a.resourceId(),
                new AllocationReleased(uuid(), Instant.now(), a.id(), a.resourceId(), a.taskId()));
    }

    public List<Map<String, Object>> overallocations(LocalDate from, LocalDate to) {
        return repository.active().stream()
                .collect(Collectors.groupingBy(Allocation::resourceId))
                .entrySet().stream()
                .map(e -> Map.<String, Object>of("resourceId", e.getKey(),
                        "peakPercent", LoadCalculator.peak(e.getValue(), from, to, 0)))
                .filter(m -> (double) m.get("peakPercent") > 100)
                .toList();
    }
    public List<Map<String, Object>> suggestions(LocalDate from, LocalDate to,
                                                 double percentage, List<String> skills) {
        if (to.isBefore(from)) {
            throw new BusinessException("INVALID_PERIOD", "Dates incohérentes");
        }
        var active = repository.active();
        var result = new ArrayList<Map<String, Object>>();
        for (var r : resources.list("HUMAN")) {
            if (!r.status().equals("ACTIVE")) continue;
            if (skills != null && !skills.stream().allMatch(
                    s -> r.skills().stream().anyMatch(o -> o.name().equalsIgnoreCase(s)))) continue;
            var mine = active.stream().filter(a -> a.resourceId().equals(r.id())).toList();
            double load = LoadCalculator.peak(mine, from, to, 0);
            if (load + percentage > 100) continue;
            if (!resources.conflicts(r.id(), from, to).isEmpty()) continue;
            result.add(Map.of("resourceId", r.id(), "name", r.name(), "currentPeakPercent", load));
        }
        result.sort(Comparator.comparingDouble(m -> (double) m.get("currentPeakPercent")));
        return result;
    }
    public List<Map<String, Object>> history(String id) {
        return repository.history(id);
    }

    public List<Allocation> byResource(String resourceId) {
        return repository.active().stream().filter(a -> a.resourceId().equals(resourceId)).toList();
    }

    private static String uuid() {
        return UUID.randomUUID().toString();
    }
    public List<Allocation> all() {
        return repository.active();
    }
}