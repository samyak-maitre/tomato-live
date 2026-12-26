package com.tomatolive.location;

import com.tomatolive.config.ApiException;
import com.tomatolive.location.LocationDtos.LocationAckResponse;
import com.tomatolive.location.LocationDtos.NearbyRidersResponse;
import com.tomatolive.location.LocationDtos.UpdateLocationRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping("/location")
    @PreAuthorize("hasAnyRole('RIDER','ADMIN')")
    public LocationAckResponse updateLocation(
            Authentication auth,
            @Valid @RequestBody UpdateLocationRequest request
    ) {
        UUID riderId = UUID.fromString(auth.getName());
        if (riderId.toString().isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid rider identity");
        }
        return locationService.updateLocation(riderId, request.lat(), request.lng());
    }

    @GetMapping("/nearby")
    public NearbyRidersResponse nearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5.0") double radiusKm,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return new NearbyRidersResponse(locationService.findNearbyActiveRiders(lat, lng, radiusKm, limit));
    }
}