package com.tomatolive.orders;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class OrderDtos {

    public record Coordinates(@NotNull Double lat, @NotNull Double lng) {}

    public record CreateOrderRequest(
            @NotNull @JsonProperty("restaurant_id") UUID restaurantId,
            @NotNull @DecimalMin("0.01") BigDecimal total,
            @Valid @NotNull @JsonProperty("pickup") Coordinates pickup,
            @Valid @NotNull @JsonProperty("dropoff") Coordinates dropoff
    ) {}

    public record UpdateStatusRequest(@NotNull OrderStatus status) {}

    public record OrderResponse(
            UUID id,
            OrderStatus status,
            BigDecimal total,
            @JsonProperty("payment_succeeded") boolean paymentSucceeded,
            @JsonProperty("customer_id") UUID customerId,
            @JsonProperty("restaurant_id") UUID restaurantId,
            @JsonProperty("rider_id") UUID riderId,
            Coordinates pickup,
            Coordinates dropoff,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt
    ) {
        public static OrderResponse from(OrderEntity o) {
            return new OrderResponse(
                    o.getId(),
                    o.getStatus(),
                    o.getTotal(),
                    o.isPaymentSucceeded(),
                    o.getCustomerId(),
                    o.getRestaurantId(),
                    o.getRiderId(),
                    new Coordinates(o.getPickupLat(), o.getPickupLng()),
                    new Coordinates(o.getDropoffLat(), o.getDropoffLng()),
                    o.getCreatedAt(),
                    o.getUpdatedAt()
            );
        }
    }
}