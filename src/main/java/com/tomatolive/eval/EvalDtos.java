package com.tomatolive.eval;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public class EvalDtos {

    public record LatLng(@NotNull Double lat, @NotNull Double lng) {}

    public record SeedActorsRequest(
            @Min(0) int riders,
            @Min(0) int restaurants,
            @Min(0) int customers,
            @Valid @NotNull LatLng near,
            @JsonProperty("rider_capacity") Integer riderCapacity
    ) {}

    public record RiderActor(UUID id, String token, int capacity) {}
    public record BasicActor(UUID id, String token) {}

    public record SeedActorsResponse(
            List<RiderActor> riders,
            List<BasicActor> restaurants,
            List<BasicActor> customers
    ) {}
}