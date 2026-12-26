package com.team.resources.reporting;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@FeignClient(name = "resource-service")
public interface ResourceApi {
    record Resource(String id, String name, double unitCost, double capacityHoursPerDay) {}

    @GetMapping("/api/resources")
    List<Resource> list();
}