package com.team.resources.resource.application;

import com.team.resources.common.events.*;
import com.team.resources.common.exception.BusinessException;
import com.team.resources.common.exception.NotFoundException;
import com.team.resources.resource.api.Requests.*;
import com.team.resources.resource.domain.*;
import com.team.resources.resource.infrastructure.firestore.*;
import com.team.resources.resource.infrastructure.kafka.ResourceEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class ResourceService {

    public record Calendar(List<Availability> availabilities, List<Reservation> reservations) {}

    private final ResourceRepository resources;
    private final AvailabilityRepository availabilities;
    private final ReservationRepository reservations;
    private final ResourceEventPublisher events;

    public ResourceService(ResourceRepository resources, AvailabilityRepository availabilities,
                           ReservationRepository reservations, ResourceEventPublisher events) {
        this.resources = resources;
        this.availabilities = availabilities;
        this.reservations = reservations;
        this.events = events;
    }

    public Resource create(ResourceRequest req) {
        return saveAndPublish(build(resources.newId(), req, ResourceStatus.ACTIVE));
    }

    public Resource update(String id, ResourceRequest req) {
        return saveAndPublish(build(id, req, get(id).status()));
    }

    public void archive(String id) {
        Resource r = get(id);
        resources.save(new Resource(r.id(), r.name(), r.type(), ResourceStatus.ARCHIVED, r.unitCost(),
                r.capacityHoursPerDay(), r.skills(), r.location(), r.state()));
    }

    public Resource get(String id) {
        return resources.findById(id)
                .orElseThrow(() -> new NotFoundException("Ressource introuvable : " + id));
    }

    public List<Resource> list(ResourceType type) {
        return resources.findAll().stream()
                .filter(r -> r.status() == ResourceStatus.ACTIVE)
                .filter(r -> type == null || r.type() == type)
                .toList();
    }

    public List<Resource> search(String skill, SkillLevel level) {
        String key = skill.toLowerCase(Locale.ROOT) + (level == null ? "" : ":" + level.name());
        return resources.findBySkillKey(key).stream()
                .filter(r -> r.status() == ResourceStatus.ACTIVE)
                .toList();
    }

    public Resource addSkill(String id, Skill skill) {
        Resource r = get(id);
        if (r.type() != ResourceType.HUMAN) {
            throw new BusinessException("NOT_HUMAN", "Seule une ressource humaine a des compétences");
        }
        List<Skill> skills = new ArrayList<>(r.skills());
        skills.removeIf(s -> s.name().equalsIgnoreCase(skill.name()));
        skills.add(skill);
        return saveAndPublish(new Resource(r.id(), r.name(), r.type(), r.status(), r.unitCost(),
                r.capacityHoursPerDay(), skills, r.location(), r.state()));
    }

    public Availability addAvailability(String id, AvailabilityRequest req) {
        get(id);
        new Period(req.startDate(), req.endDate());
        Availability saved = availabilities.save(id,
                new Availability(null, req.startDate(), req.endDate(), req.type()));
        events.publish(id, new AvailabilityChanged(uuid(), Instant.now(), id,
                saved.startDate(), saved.endDate(), saved.type().name()));
        return saved;
    }

    public Calendar calendar(String id, LocalDate from, LocalDate to) {
        get(id);
        Period period = new Period(from, to);
        return new Calendar(
                availabilities.findByResource(id).stream()
                        .filter(a -> period.overlaps(new Period(a.startDate(), a.endDate())))
                        .toList(),
                reservations.findByEquipment(id).stream()
                        .filter(r -> period.overlaps(new Period(r.startDate(), r.endDate())))
                        .toList());
    }

    /** Utilisé par allocation-service (Sprint 3, règle RG4). */
    public List<Availability> conflicts(String id, LocalDate from, LocalDate to) {
        return calendar(id, from, to).availabilities().stream()
                .filter(a -> a.type() != AvailabilityType.WORK)
                .toList();
    }

    public Reservation reserve(String equipmentId, ReservationRequest req) {
        Resource r = get(equipmentId);
        if (r.type() != ResourceType.MATERIAL || r.status() != ResourceStatus.ACTIVE) {
            throw new BusinessException("NOT_RESERVABLE", "Seul un matériel actif peut être réservé");
        }
        Period period = new Period(req.startDate(), req.endDate());
        Reservation saved = reservations.reserveIfFree(equipmentId, req.taskId(), period)
                .orElseThrow(() -> new BusinessException("ALREADY_RESERVED",
                        "Équipement déjà réservé sur cette période"));
        events.publish(equipmentId, new EquipmentReserved(uuid(), Instant.now(), equipmentId,
                saved.taskId(), saved.startDate(), saved.endDate()));
        return saved;
    }

    private Resource build(String id, ResourceRequest req, ResourceStatus status) {
        boolean human = req.type() == ResourceType.HUMAN;
        double capacity = req.capacityHoursPerDay() != null ? req.capacityHoursPerDay() : (human ? 8 : 0);
        List<Skill> skills = human && req.skills() != null ? req.skills() : List.of();
        return new Resource(id, req.name(), req.type(), status, req.unitCost(), capacity,
                skills, req.location(), req.state());
    }

    // ResourceCreated sert aussi de mise à jour : le consommateur écrase sa vue
    private Resource saveAndPublish(Resource r) {
        resources.save(r);
        events.publish(r.id(), new ResourceCreated(uuid(), Instant.now(), r.id(), r.name(),
                r.type().name(), r.unitCost(), r.capacityHoursPerDay()));
        return r;
    }

    private static String uuid() {
        return UUID.randomUUID().toString();
    }
}
