package com.team.resources.allocation;

import com.team.resources.allocation.api.AllocationRequest;
import com.team.resources.allocation.application.AllocationService;
import com.team.resources.allocation.client.ResourceClient.*;
import com.team.resources.allocation.client.ResourceGateway;
import com.team.resources.allocation.domain.*;
import com.team.resources.allocation.infrastructure.AllocationRepository;
import com.team.resources.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AllocationRulesTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 3, 1);
    private static final LocalDate FRIDAY = LocalDate.of(2027, 3, 5);

    private final AllocationRepository repository = mock(AllocationRepository.class);
    private final ResourceGateway resources = mock(ResourceGateway.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private final AllocationService service = new AllocationService(repository, resources, kafka);

    @BeforeEach
    void setUp() {
        when(repository.newId()).thenReturn("A1");
        resource("HUMAN");
    }

    private void resource(String type) {
        when(resources.get("R1")).thenReturn(new ResourceDto("R1", "Ali", type, "ACTIVE", 8,
                List.of(new SkillDto("Java", null))));
    }

    private AllocationRequest request(LocalDate to, String skill) {
        return new AllocationRequest("R1", "T1", "P1", MONDAY, to, 75, List.of(skill), false);
    }

    private String errorCode(AllocationRequest req) {
        return assertThrows(BusinessException.class, () -> service.create(req)).getCode();
    }

    @Test
    void validAllocation() {
        when(repository.save(any())).thenReturn(75.0);
        assertEquals("ACTIVE", service.create(request(FRIDAY, "java")).status());
    }

    @Test
    void invalidPeriod() {
        assertEquals("INVALID_PERIOD", errorCode(request(MONDAY.minusDays(1), "Java")));
    }

    @Test
    void equipmentNotAllocatable() {
        resource("MATERIAL");
        assertEquals("NOT_ALLOCATABLE", errorCode(request(FRIDAY, "Java")));
    }

    @Test
    void missingSkill() {
        assertEquals("MISSING_SKILL", errorCode(request(FRIDAY, "Python")));
    }

    @Test
    void unavailable() {
        when(resources.conflicts("R1", MONDAY, FRIDAY))
                .thenReturn(List.of(new AvailabilityDto("2027-03-01", "2027-03-02", "LEAVE")));
        assertEquals("UNAVAILABLE", errorCode(request(FRIDAY, "Java")));
    }

    @Test
    void overallocationRefused() {
        when(repository.save(any())).thenReturn(150.0);
        assertEquals("OVERALLOCATION", errorCode(request(FRIDAY, "Java")));
        verifyNoInteractions(kafka);
    }

    @Test
    void weekendIgnored() {
        var a = new Allocation("A1", "R1", "T1", "P1", MONDAY, MONDAY.plusDays(6), 50, "ACTIVE", false);
        assertEquals(0, LoadCalculator.peak(List.of(a), MONDAY.plusDays(5), MONDAY.plusDays(6), 0));
        assertEquals(75, LoadCalculator.peak(List.of(a), MONDAY, FRIDAY, 25));
    }
}