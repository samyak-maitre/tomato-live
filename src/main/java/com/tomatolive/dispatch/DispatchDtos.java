package com.tomatolive.dispatch;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class DispatchDtos {

    public record OfferResponse(
            UUID id,
            @JsonProperty("order_id") UUID orderId,
            @JsonProperty("rider_id") UUID riderId,
            OfferStatus status,
            @JsonProperty("distance_km") double distanceKm,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("expires_at") Instant expiresAt,
            @JsonProperty("responded_at") Instant respondedAt
    ) {}

    public record DispatchResultResponse(
            @JsonProperty("order_id") UUID orderId,
            String status,
            @JsonProperty("active_offer") OfferResponse activeOffer,
            @JsonProperty("assigned_rider_id") UUID assignedRiderId
    ) {}

    public record SweepResponse(
            @JsonProperty("expired_count") int expiredCount,
            @JsonProperty("failover_offers_created") int failoverOffersCreated
    ) {}

    public record OfferListResponse(
            List<OfferResponse> offers
    ) {}
}