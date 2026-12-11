package io.github.mpsk.orderservice.infrastructure.adapter.in.web.controller;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.health.Status;
import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.health.StatusDto;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public StatusDto getServiceStatus() {
        return new StatusDto("order-service", Status.UP);
    }
}