package io.github.mpsk.orderservice.infrastructure.web.controller;

import io.github.mpsk.orderservice.application.port.input.CreateOrderUseCase;
import io.github.mpsk.orderservice.application.port.input.GetOrderUseCase;
import io.github.mpsk.orderservice.domain.Order;
import io.github.mpsk.orderservice.infrastructure.web.dto.OrderRequestDto;
import io.github.mpsk.orderservice.infrastructure.web.dto.OrderResponseDto;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;
    private final GetOrderUseCase getOrderUseCase;

    public OrderController(CreateOrderUseCase createOrderUseCase, GetOrderUseCase getOrderUseCase) {
        this.createOrderUseCase = createOrderUseCase;
        this.getOrderUseCase = getOrderUseCase;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderResponseDto> create(@RequestBody OrderRequestDto req) {
        Order order = createOrderUseCase.create(req.customerId(), req.totalAmount());
        return ResponseEntity
                .created(
                        ServletUriComponentsBuilder
                                .fromCurrentContextPath()
                                .path("/api/v1/orders/{id}")
                                .buildAndExpand(order.getId())
                                .toUri()
                )
                .body(OrderResponseDto.from(order));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderResponseDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(
                OrderResponseDto.from(getOrderUseCase.get(id))
        );
    }
}
