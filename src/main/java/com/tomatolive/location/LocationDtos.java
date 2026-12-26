package com.tomatolive.location;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public class LocationDtos {

    public record UpdateLocationRequest(
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double lng,
            Double heading,
            Double speed
    ) {}

    public record LocationAckResponse(
            String status,
            @JsonProperty("rider_id") UUID riderId,
            double lat,
            double lng,
            @JsonProperty("ttl_seconds") long ttlSeconds
    ) {}

    public record NearbyRider(
            @JsonProperty("rider_id") UUID riderId,
            double lat,
            double lng,
            @JsonProperty("distance_km") double distanceKm
    ) {}

    public record NearbyRidersResponse(
            List<NearbyRider> riders
    ) {}
}