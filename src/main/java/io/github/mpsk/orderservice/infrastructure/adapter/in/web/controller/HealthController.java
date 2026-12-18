package io.github.mpsk.orderservice.infrastructure.adapter.in.web.controller;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.health.Status;
import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.health.StatusDto;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StatusDto> getServiceStatus(
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        String effectiveCorrelationId = (correlationId != null && !correlationId.isBlank())
                ? correlationId
                : UUID.randomUUID().toString();
        return ResponseEntity
                .ok()
                .header("X-Correlation-Id", effectiveCorrelationId)
                .body(new StatusDto("order-service", Status.UP));
    }
}