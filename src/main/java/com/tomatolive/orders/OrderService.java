package com.tomatolive.orders;

import com.tomatolive.config.ApiException;
import com.tomatolive.orders.OrderDtos.CreateOrderRequest;
import com.tomatolive.orders.OrderDtos.OrderResponse;
import com.tomatolive.dispatch.DispatchService;
import com.tomatolive.tracking.TrackingStreamService;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final Optional<DispatchTrigger> dispatchTrigger;
    private final DispatchService dispatchService;
private final TrackingStreamService trackingStreamService;

    public OrderService(
            OrderRepository orderRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            Optional<DispatchTrigger> dispatchTrigger,
            @Lazy DispatchService dispatchService,
        TrackingStreamService trackingStreamService
    ) {
        this.orderRepository = orderRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.dispatchTrigger = dispatchTrigger;
        this.dispatchService = dispatchService;
        this.trackingStreamService = trackingStreamService;
    }

    @Transactional
    public OrderResponse createOrder(UUID actorId, String actorRole, String idempotencyKey, CreateOrderRequest req) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MISSING_IDEMPOTENCY_KEY", "Idempotency-Key header is required");
        }

        UUID customerId = actorId;
        if ("ADMIN".equals(actorRole)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Admins cannot place customer orders directly");
        }

        String hash = hashRequest(customerId, req);

        Optional<IdempotencyKeyEntity> existing = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyKeyEntity record = existing.get();
            if (!record.getRequestHash().equals(hash)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "IDEMPOTENCY_KEY_REUSED",
                        "Idempotency-Key was already used with a different payload"
                );
            }
            OrderEntity existingOrder = orderRepository.findById(record.getOrderId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
            return OrderResponse.from(existingOrder);
        }

        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                customerId,
                req.restaurantId(),
                req.total(),
                req.pickup().lat(),
                req.pickup().lng(),
                req.dropoff().lat(),
                req.dropoff().lng()
        );
        orderRepository.save(order);

        try {
            idempotencyKeyRepository.saveAndFlush(new IdempotencyKeyEntity(idempotencyKey, hash, order.getId()));
        } catch (DataIntegrityViolationException ex) {
            IdempotencyKeyEntity raced = idempotencyKeyRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> ex);
            if (!raced.getRequestHash().equals(hash)) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "IDEMPOTENCY_KEY_REUSED",
                        "Idempotency-Key was already used with a different payload"
                );
            }
            OrderEntity racedOrder = orderRepository.findById(raced.getOrderId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
            return OrderResponse.from(racedOrder);
        }

        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, UUID actorId, String actorRole, OrderStatus targetStatus) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        OrderStatus current = order.getStatus();
        if (current == targetStatus) {
            return OrderResponse.from(order);
        }

        if (!current.canTransitionTo(targetStatus)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Cannot transition order from " + current + " to " + targetStatus
            );
        }

        enforceRoleAndOwnership(order, actorId, actorRole, targetStatus);

        if (targetStatus == OrderStatus.ACCEPTED && !order.isPaymentSucceeded()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "PAYMENT_REQUIRED",
                    "Order cannot be accepted before payment succeeds"
            );
        }

        order.setStatus(targetStatus);
        final OrderEntity savedOrder = orderRepository.save(order);

        if (targetStatus == OrderStatus.READY) {
            dispatchTrigger.ifPresent(trigger -> trigger.onOrderReady(savedOrder.getId()));
        }

        if (savedOrder.getRiderId() != null
                && (targetStatus == OrderStatus.DELIVERED || targetStatus == OrderStatus.CANCELLED)) {
            dispatchService.releaseRiderCapacity(savedOrder.getRiderId());
        }

        trackingStreamService.publishOrderStatus(
                savedOrder.getId(),
                savedOrder.getStatus().name(),
                savedOrder.getRiderId()
        );

        return OrderResponse.from(savedOrder);
    }

    private void enforceRoleAndOwnership(OrderEntity order, UUID actorId, String actorRole, OrderStatus targetStatus) {
        if ("ADMIN".equals(actorRole)) {
            return;
        }
        switch (targetStatus) {
            case ACCEPTED, READY -> {
                if (!"RESTAURANT".equals(actorRole) || !order.getRestaurantId().equals(actorId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the owning restaurant can perform " + targetStatus);
                }
            }
            case PICKED_UP, DELIVERED -> {
                if (!"RIDER".equals(actorRole) || !actorId.equals(order.getRiderId())) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the assigned rider can perform " + targetStatus);
                }
            }
            case CANCELLED -> {
                boolean isOwner = actorId.equals(order.getCustomerId()) || actorId.equals(order.getRestaurantId());
                if (!isOwner) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only customer, restaurant, or admin can cancel");
                }
            }
            case PLACED -> throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION", "Cannot transition back to PLACED");
        }
    }

    private String hashRequest(UUID customerId, CreateOrderRequest req) {
        String canonical = customerId + "|" + req.restaurantId() + "|" + req.total().stripTrailingZeros().toPlainString()
                + "|" + req.pickup().lat() + "," + req.pickup().lng()
                + "|" + req.dropoff().lat() + "," + req.dropoff().lng();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}