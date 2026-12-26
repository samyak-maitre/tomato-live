package com.tomatolive.orders;

import com.tomatolive.config.ApiException;
import com.tomatolive.orders.OrderDtos.CreateOrderRequest;
import com.tomatolive.orders.OrderDtos.OrderResponse;
import com.tomatolive.orders.OrderDtos.UpdateStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public OrderResponse createOrder(
            Authentication auth,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        UUID actorId = UUID.fromString(auth.getName());
        String role = extractRole(auth);
        return orderService.createOrder(actorId, role, idempotencyKey, request);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable UUID id) {
        return orderService.getOrder(id);
    }

    @PostMapping("/{id}/status")
    public OrderResponse updateStatus(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        UUID actorId = UUID.fromString(auth.getName());
        String role = extractRole(auth);
        return orderService.updateStatus(id, actorId, role, request.status());
    }

    private String extractRole(Authentication auth) {
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Missing role"));
    }
}