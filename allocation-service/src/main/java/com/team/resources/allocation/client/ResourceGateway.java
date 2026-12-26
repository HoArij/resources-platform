package com.team.resources.allocation.client;

import com.team.resources.common.exception.BusinessException;
import com.team.resources.common.exception.NotFoundException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.util.List;

@Component
public class ResourceGateway {

    private final ResourceClient client;

    public ResourceGateway(ResourceClient client) {
        this.client = client;
    }

    @Retry(name = "resources", fallbackMethod = "getFailed")
    @CircuitBreaker(name = "resources")
    public ResourceClient.ResourceDto get(String id) {
        return client.get(id);
    }

    @Retry(name = "resources", fallbackMethod = "conflictsFailed")
    @CircuitBreaker(name = "resources")
    public List<ResourceClient.AvailabilityDto> conflicts(String id, LocalDate from, LocalDate to) {
        return client.conflicts(id, from.toString(), to.toString());
    }

    private ResourceClient.ResourceDto getFailed(String id, Throwable t) {
        throw translate(t);
    }

    private List<ResourceClient.AvailabilityDto> conflictsFailed(String id, LocalDate from,
                                                                 LocalDate to, Throwable t) {
        throw translate(t);
    }
    @Retry(name = "resources", fallbackMethod = "listFailed")
    @CircuitBreaker(name = "resources")
    public List<ResourceClient.ResourceDto> list(String type) {
        return client.list(type);
    }

    private List<ResourceClient.ResourceDto> listFailed(String type, Throwable t) {
        throw translate(t);
    }
    private BusinessException translate(Throwable t) {
        if (t instanceof FeignException.NotFound) return new NotFoundException("Ressource introuvable");
        return new BusinessException("RESOURCE_SERVICE_DOWN", "resource-service indisponible");
    }
}