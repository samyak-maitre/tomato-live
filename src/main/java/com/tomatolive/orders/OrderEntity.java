package com.tomatolive.orders;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_orders_restaurant", columnList = "restaurantId"),
                @Index(name = "idx_orders_rider", columnList = "riderId"),
                @Index(name = "idx_orders_status", columnList = "status")
        }
)
public class OrderEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID customerId;

    @Column(nullable = false)
    private UUID restaurantId;

    private UUID riderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private boolean paymentSucceeded = false;

    @Column(nullable = false)
    private double pickupLat;

    @Column(nullable = false)
    private double pickupLng;

    @Column(nullable = false)
    private double dropoffLat;

    @Column(nullable = false)
    private double dropoffLng;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    public OrderEntity() {}

    public OrderEntity(
            UUID id,
            UUID customerId,
            UUID restaurantId,
            BigDecimal total,
            double pickupLat,
            double pickupLng,
            double dropoffLat,
            double dropoffLng
    ) {
        this.id = id;
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.status = OrderStatus.PLACED;
        this.total = total;
        this.paymentSucceeded = false;
        this.pickupLat = pickupLat;
        this.pickupLng = pickupLng;
        this.dropoffLat = dropoffLat;
        this.dropoffLng = dropoffLng;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getRestaurantId() { return restaurantId; }
    public UUID getRiderId() { return riderId; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public boolean isPaymentSucceeded() { return paymentSucceeded; }
    public double getPickupLat() { return pickupLat; }
    public double getPickupLng() { return pickupLng; }
    public double getDropoffLat() { return dropoffLat; }
    public double getDropoffLng() { return dropoffLng; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setRiderId(UUID riderId) { this.riderId = riderId; }
    public void setStatus(OrderStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }
    public void setPaymentSucceeded(boolean paymentSucceeded) {
        this.paymentSucceeded = paymentSucceeded;
        this.updatedAt = Instant.now();
    }
}