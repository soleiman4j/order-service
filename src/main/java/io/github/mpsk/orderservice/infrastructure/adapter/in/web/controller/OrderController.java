package io.github.mpsk.orderservice.infrastructure.adapter.in.web.controller;

import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.application.port.in.CreateOrderUseCase;
import io.github.mpsk.orderservice.application.port.in.GetOrderUseCase;
import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order.OrderRequestDto;
import io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order.OrderResponseDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;
    private final GetOrderUseCase getOrderUseCase;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderResponseDto> create(
            @RequestHeader("Idempotency-Key") @NotNull UUID idempotencyKey,
            @RequestBody @Valid OrderRequestDto req) {
        CreateOrderResult res = createOrderUseCase.create(
                new CreateOrderCommand(
                        req.customerId(),
                        req.items().stream()
                                .map(i -> new CreateOrderCommand.OrderItemCommand(i.productId(), i.quantity(), i.unitPrice()))
                                .toList(),
                        idempotencyKey
                )
        );
        return ResponseEntity
                .created(
                        ServletUriComponentsBuilder
                                .fromCurrentContextPath()
                                .path("/api/v1/orders/{id}")
                                .buildAndExpand(res.id())
                                .toUri()
                )
                .body(OrderResponseDto.from(res));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrderResponseDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(
                OrderResponseDto.from(getOrderUseCase.get(id))
        );
    }
}
