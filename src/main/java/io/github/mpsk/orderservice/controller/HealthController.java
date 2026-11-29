package io.github.mpsk.orderservice.controller;

import io.github.mpsk.orderservice.dto.StatusDto;
import io.github.mpsk.orderservice.dto.Status;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StatusDto> getServiceStatus() {
        StatusDto status = new StatusDto("order-service", Status.UP);
        return ResponseEntity.ok(status);
    }
}