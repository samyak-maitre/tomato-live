package com.tomatolive.tracking;

import com.tomatolive.config.ApiException;
import com.tomatolive.orders.OrderEntity;
import com.tomatolive.orders.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class TrackingController {

    private final OrderRepository orderRepository;
    private final TrackingStreamService streamService;

    public TrackingController(OrderRepository orderRepository, TrackingStreamService streamService) {
        this.orderRepository = orderRepository;
        this.streamService = streamService;
    }

    @GetMapping(value = "/{orderId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER','RESTAURANT','RIDER','ADMIN')")
    public SseEmitter streamOrder(@PathVariable UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        return streamService.subscribe(order.getId(), order.getStatus().name(), order.getRiderId());
    }
}