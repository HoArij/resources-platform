package com.team.resources.resource.api;

import com.team.resources.resource.api.Requests.*;
import com.team.resources.resource.application.ResourceService;
import com.team.resources.resource.domain.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ResourceController {

    private final ResourceService service;

    public ResourceController(ResourceService service) {
        this.service = service;
    }

    @PostMapping("/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public Resource create(@Valid @RequestBody ResourceRequest req) {
        return service.create(req);
    }

    @GetMapping("/resources")
    public List<Resource> list(@RequestParam(required = false) ResourceType type) {
        return service.list(type);
    }

    @GetMapping("/resources/search")
    public List<Resource> search(@RequestParam String skill,
                                 @RequestParam(required = false) SkillLevel level) {
        return service.search(skill, level);
    }

    @GetMapping("/resources/{id}")
    public Resource get(@PathVariable String id) {
        return service.get(id);
    }

    @PutMapping("/resources/{id}")
    public Resource update(@PathVariable String id, @Valid @RequestBody ResourceRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/resources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable String id) {
        service.archive(id);
    }

    @PostMapping("/resources/{id}/skills")
    public Resource addSkill(@PathVariable String id, @Valid @RequestBody Skill skill) {
        return service.addSkill(id, skill);
    }

    @PostMapping("/resources/{id}/availabilities")
    @ResponseStatus(HttpStatus.CREATED)
    public Availability addAvailability(@PathVariable String id,
                                        @Valid @RequestBody AvailabilityRequest req) {
        return service.addAvailability(id, req);
    }

    @GetMapping("/resources/{id}/calendar")
    public ResourceService.Calendar calendar(@PathVariable String id,
                                             @RequestParam LocalDate from,
                                             @RequestParam LocalDate to) {
        return service.calendar(id, from, to);
    }

    @GetMapping("/resources/{id}/availabilities/conflicts")
    public List<Availability> conflicts(@PathVariable String id,
                                        @RequestParam LocalDate from,
                                        @RequestParam LocalDate to) {
        return service.conflicts(id, from, to);
    }

    @PostMapping("/equipments/{id}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public Reservation reserve(@PathVariable String id, @Valid @RequestBody ReservationRequest req) {
        return service.reserve(id, req);
    }
}
