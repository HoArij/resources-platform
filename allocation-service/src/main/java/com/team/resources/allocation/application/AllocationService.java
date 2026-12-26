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
import java.util.*;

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
        if (req.endDate().isBefore(req.startDate())) {                    // RG3
            throw new BusinessException("INVALID_PERIOD", "Dates incohérentes");
        }
        var r = resources.get(req.resourceId());
        if (!r.type().equals("HUMAN") || !r.status().equals("ACTIVE")) {
            throw new BusinessException("NOT_ALLOCATABLE", "Ressource non affectable");
        }
        if (req.requiredSkills() != null && !req.requiredSkills().stream()  // RG2
                .allMatch(s -> r.skills().stream().anyMatch(o -> o.name().equalsIgnoreCase(s)))) {
            throw new BusinessException("MISSING_SKILL", "Compétence requise manquante");
        }
        if (!resources.conflicts(r.id(), req.startDate(), req.endDate()).isEmpty()) { // RG4
            throw new BusinessException("UNAVAILABLE", "Ressource indisponible");
        }
        var a = new Allocation(repository.newId(), r.id(), req.taskId(), req.projectId(),
                req.startDate(), req.endDate(), req.percentage(), "ACTIVE", req.explicitValidation());
        double peak = repository.save(a);
        if (peak > 100 && !req.explicitValidation()) {                    // RG1
            throw new BusinessException("OVERALLOCATION",
                    "Capacité dépassée : validez avec explicitValidation=true");
        }
        kafka.send(KafkaTopics.ALLOCATION_EVENTS, r.id(), new ResourceAllocated(
                uuid(), Instant.now(), a.id(), r.id(), a.taskId(), a.projectId(),
                a.startDate(), a.endDate(), a.percentage()));
        if (peak > 100) {                                                 // UC4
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
        kafka.send(KafkaTopics.ALLOCATION_EVENTS, a.resourceId(),
                new AllocationReleased(uuid(), Instant.now(), id, a.resourceId(), a.taskId()));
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
}