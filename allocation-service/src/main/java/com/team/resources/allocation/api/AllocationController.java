package com.team.resources.allocation.api;

import com.team.resources.allocation.application.AllocationService;
import com.team.resources.allocation.domain.*;
import com.team.resources.common.exception.BusinessException;
import com.team.resources.common.exception.ErrorResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AllocationController {

    private final AllocationService service;

    public AllocationController(AllocationService service) {
        this.service = service;
    }

    @PostMapping("/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    public Allocation create(@Valid @RequestBody AllocationRequest req) {
        return service.create(req);
    }

    @PutMapping("/allocations/{id}")
    public Allocation update(@PathVariable String id, @Valid @RequestBody AllocationRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/allocations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable String id) {
        service.release(id);
    }

    @GetMapping("/allocations/overallocations")
    public List<Map<String, Object>> overallocations(@RequestParam LocalDate from,
                                                     @RequestParam LocalDate to) {
        return service.overallocations(from, to);
    }

    @GetMapping("/allocations/{id}/history")
    public List<Map<String, Object>> history(@PathVariable String id) {
        return service.history(id);
    }

    @GetMapping("/resources/{id}/workload")
    public Map<String, Object> workload(@PathVariable String id,
                                        @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return Map.of("peakPercent", LoadCalculator.peak(service.byResource(id), from, to, 0));
    }
    @GetMapping("/allocations/suggestions")
    public List<Map<String, Object>> suggestions(@RequestParam LocalDate from,
                                                 @RequestParam LocalDate to,
                                                 @RequestParam double percentage,
                                                 @RequestParam(required = false) List<String> skills) {
        return service.suggestions(from, to, percentage, skills);
    }
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> error(BusinessException e) {
        var status = switch (e.getCode()) {
            case "NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "RESOURCE_SERVICE_DOWN" -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status)
                .body(new ErrorResponse(e.getCode(), e.getMessage(), Instant.now()));
    }
    @GetMapping("/allocations")
    public List<Allocation> all() {
        return service.all();
    }
}