package com.tomatolive.location;

import com.tomatolive.location.LocationDtos.LocationAckResponse;
import com.tomatolive.location.LocationDtos.UpdateLocationRequest;
import com.tomatolive.location.LocationDtos.NearbyRidersResponse;
import com.tomatolive.orders.OrderEntity;
import com.tomatolive.orders.OrderRepository;
import com.tomatolive.orders.OrderStatus;
import com.tomatolive.tracking.TrackingStreamService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class LocationController {

    private static final List<OrderStatus> ACTIVE_TRACKING_STATUSES = List.of(
            OrderStatus.ASSIGNED,
            OrderStatus.PICKED_UP
    );

    private final LocationService locationService;
    private final OrderRepository orderRepository;
    private final TrackingStreamService trackingStreamService;

    public LocationController(
            LocationService locationService,
            OrderRepository orderRepository,
            TrackingStreamService trackingStreamService
    ) {
        this.locationService = locationService;
        this.orderRepository = orderRepository;
        this.trackingStreamService = trackingStreamService;
    }

    @PostMapping("/location")
    @PreAuthorize("hasRole('RIDER')")
    public LocationAckResponse updateLocation(
            @RequestBody UpdateLocationRequest request,
            Authentication auth
    ) {
        UUID riderId = UUID.fromString(auth.getName());
        LocationAckResponse ack = locationService.updateLocation(riderId, request.lat(), request.lng());

        List<OrderEntity> activeOrders = orderRepository.findByRiderIdAndStatusIn(riderId, ACTIVE_TRACKING_STATUSES);
        for (OrderEntity order : activeOrders) {
            trackingStreamService.publishRiderLocation(
                    order.getId(),
                    riderId,
                    request.lat(),
                    request.lng(),
                    request.heading(),
                    request.speed()
            );
        }

        return ack;
    }

    @GetMapping("/nearby")
    public NearbyRidersResponse nearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "5") double radiusKm,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return new NearbyRidersResponse(locationService.findNearbyActiveRiders(lat, lng, radiusKm, limit));
    }
}