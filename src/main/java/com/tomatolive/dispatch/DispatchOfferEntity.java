package com.tomatolive.dispatch;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "dispatch_offers",
        indexes = {
                @Index(name = "idx_offers_order_status", columnList = "order_id,status"),
                @Index(name = "idx_offers_status_expires", columnList = "status,expires_at")
        }
)
public class DispatchOfferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "rider_id", nullable = false)
    private UUID riderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OfferStatus status;

    @Column(name = "distance_km", nullable = false)
    private double distanceKm;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    public DispatchOfferEntity() {}

    public DispatchOfferEntity(UUID orderId, UUID riderId, double distanceKm, Instant expiresAt) {
        this.orderId = orderId;
        this.riderId = riderId;
        this.distanceKm = distanceKm;
        this.status = OfferStatus.OFFERED;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    public UUID getId() { return id; }
    public UUID getOrderId() { return orderId; }
    public UUID getRiderId() { return riderId; }
    public OfferStatus getStatus() { return status; }
    public void setStatus(OfferStatus status) { this.status = status; }
    public double getDistanceKm() { return distanceKm; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRespondedAt() { return respondedAt; }
    public void setRespondedAt(Instant respondedAt) { this.respondedAt = respondedAt; }
}