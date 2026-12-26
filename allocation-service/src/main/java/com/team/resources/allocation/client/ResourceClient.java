package com.team.resources.allocation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@FeignClient(name = "resource-service")
public interface ResourceClient {

    record SkillDto(String name, String level) {}
    record ResourceDto(String id, String name, String type, String status,
                       double capacityHoursPerDay, List<SkillDto> skills) {}
    record AvailabilityDto(String startDate, String endDate, String type) {}

    @GetMapping("/api/resources/{id}")
    ResourceDto get(@PathVariable("id") String id);

    @GetMapping("/api/resources/{id}/availabilities/conflicts")
    List<AvailabilityDto> conflicts(@PathVariable("id") String id,
                                    @RequestParam("from") String from,
                                    @RequestParam("to") String to);
    @GetMapping("/api/resources")
    List<ResourceDto> list(@RequestParam("type") String type);
}