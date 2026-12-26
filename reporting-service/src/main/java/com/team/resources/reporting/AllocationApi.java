package com.team.resources.reporting;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.time.LocalDate;
import java.util.List;

@FeignClient(name = "allocation-service")
public interface AllocationApi {
    record Allocation(String resourceId, LocalDate startDate, LocalDate endDate, double percentage) {}

    @GetMapping("/api/allocations")
    List<Allocation> list();
}