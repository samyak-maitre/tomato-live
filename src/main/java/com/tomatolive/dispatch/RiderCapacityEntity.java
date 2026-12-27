package com.tomatolive.dispatch;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "rider_capacities")
public class RiderCapacityEntity {

    @Id
    @Column(name = "rider_id", nullable = false)
    private UUID riderId;

    @Column(name = "max_active_orders", nullable = false)
    private int maxActiveOrders = 2;

    @Column(name = "active_orders", nullable = false)
    private int activeOrders = 0;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public RiderCapacityEntity() {}

    public RiderCapacityEntity(UUID riderId, int maxActiveOrders) {
        this.riderId = riderId;
        this.maxActiveOrders = maxActiveOrders;
        this.activeOrders = 0;
        this.updatedAt = Instant.now();
    }

    public UUID getRiderId() { return riderId; }
    public int getMaxActiveOrders() { return maxActiveOrders; }
    public void setMaxActiveOrders(int maxActiveOrders) { this.maxActiveOrders = maxActiveOrders; }
    public int getActiveOrders() { return activeOrders; }
    public void setActiveOrders(int activeOrders) { this.activeOrders = activeOrders; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}