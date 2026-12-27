package com.tomatolive.dispatch;

import com.tomatolive.config.ApiException;
import com.tomatolive.dispatch.DispatchDtos.*;
import com.tomatolive.location.LocationDtos.NearbyRider;
import com.tomatolive.location.LocationService;
import com.tomatolive.orders.OrderEntity;
import com.tomatolive.orders.OrderRepository;
import com.tomatolive.orders.OrderStatus;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tomatolive.tracking.TrackingStreamService;

import java.time.Duration;
import java.time.Instant;
import java.util.*;



@Service
public class DispatchService {

    private static final Duration OFFER_TTL = Duration.ofSeconds(30);
    private static final double DEFAULT_RADIUS_KM = 10.0;
    private static final int DEFAULT_MAX_CAPACITY = 2;

    private final OrderRepository orderRepository;
    private final DispatchOfferRepository offerRepository;
    private final RiderCapacityRepository capacityRepository;
    private final LocationService locationService;
    private final TrackingStreamService trackingStreamService;

    public DispatchService(
            OrderRepository orderRepository,
            DispatchOfferRepository offerRepository,
            RiderCapacityRepository capacityRepository,
            LocationService locationService,
            TrackingStreamService trackingStreamService
    ) {
        this.orderRepository = orderRepository;
        this.offerRepository = offerRepository;
        this.capacityRepository = capacityRepository;
        this.locationService = locationService;
        this.trackingStreamService = trackingStreamService;
    }

    @Transactional
    public DispatchResultResponse dispatchOrder(UUID orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getRiderId() != null) {
            return new DispatchResultResponse(order.getId(), "ALREADY_ASSIGNED", null, order.getRiderId());
        }

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_NOT_DISPATCHABLE", "Order cannot be dispatched");
        }

        List<DispatchOfferEntity> existing = offerRepository.findByOrderIdOrderByCreatedAtDesc(orderId);
        Instant now = Instant.now();
        Optional<DispatchOfferEntity> activeOffer = existing.stream()
                .filter(o -> o.getStatus() == OfferStatus.OFFERED && o.getExpiresAt().isAfter(now))
                .findFirst();

        if (activeOffer.isPresent()) {
            return new DispatchResultResponse(order.getId(), "OFFER_ACTIVE", toResponse(activeOffer.get()), null);
        }

        Set<UUID> triedRiders = new HashSet<>();
        for (DispatchOfferEntity o : existing) {
            triedRiders.add(o.getRiderId());
        }

        List<NearbyRider> candidates = locationService.findNearbyActiveRiders(
                order.getPickupLat(),
                order.getPickupLng(),
                DEFAULT_RADIUS_KM,
                20
        );

        for (NearbyRider candidate : candidates) {
            UUID riderId = candidate.riderId();
            if (triedRiders.contains(riderId)) {
                continue;
            }

            RiderCapacityEntity cap = ensureCapacityRow(riderId);
            if (cap.getActiveOrders() >= cap.getMaxActiveOrders()) {
                continue;
            }

            DispatchOfferEntity offer = new DispatchOfferEntity(
                    orderId,
                    riderId,
                    candidate.distanceKm(),
                    now.plus(OFFER_TTL)
            );
            offerRepository.save(offer);

            if (order.getStatus() == OrderStatus.ACCEPTED || order.getStatus() == OrderStatus.PREPARING) {
                order.setStatus(OrderStatus.DISPATCHING);
                orderRepository.save(order);
            }

            return new DispatchResultResponse(order.getId(), "OFFER_CREATED", toResponse(offer), null);
        }

        return new DispatchResultResponse(order.getId(), "NO_ELIGIBLE_RIDER", null, null);
    }

    @Transactional
    public OfferResponse acceptOffer(UUID offerId, UUID actorRiderId, boolean isAdmin) {
        DispatchOfferEntity offer = offerRepository.findByIdForUpdate(offerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OFFER_NOT_FOUND", "Dispatch offer not found"));

        if (!isAdmin && !offer.getRiderId().equals(actorRiderId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Offer belongs to another rider");
        }

        if (offer.getStatus() != OfferStatus.OFFERED) {
            throw new ApiException(HttpStatus.CONFLICT, "OFFER_NOT_ACTIVE", "Offer is no longer active");
        }

        if (offer.getExpiresAt().isBefore(Instant.now())) {
            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(Instant.now());
            offerRepository.save(offer);
            dispatchOrder(offer.getOrderId());
            throw new ApiException(HttpStatus.CONFLICT, "OFFER_EXPIRED", "Dispatch offer has expired");
        }

        OrderEntity order = orderRepository.findById(offer.getOrderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        if (order.getRiderId() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_ALREADY_ASSIGNED", "Order already has an assigned rider");
        }

        RiderCapacityEntity capacity = capacityRepository.findByIdForUpdate(offer.getRiderId())
                .orElseGet(() -> ensureCapacityRow(offer.getRiderId()));

        if (capacity.getActiveOrders() >= capacity.getMaxActiveOrders()) {
            throw new ApiException(HttpStatus.CONFLICT, "RIDER_AT_CAPACITY", "Rider has reached maximum active orders");
        }

        capacity.setActiveOrders(capacity.getActiveOrders() + 1);
        capacity.setUpdatedAt(Instant.now());
        capacityRepository.save(capacity);

        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setRespondedAt(Instant.now());
        offerRepository.save(offer);

        order.setRiderId(offer.getRiderId());
        order.setStatus(OrderStatus.ASSIGNED);
        orderRepository.save(order);

        // Expire any other competing offers for this order
        for (DispatchOfferEntity other : offerRepository.findByOrderIdOrderByCreatedAtDesc(order.getId())) {
        if (!other.getId().equals(offer.getId()) && other.getStatus() == OfferStatus.OFFERED) {
            other.setStatus(OfferStatus.EXPIRED);
            other.setRespondedAt(Instant.now());
            offerRepository.save(other);
        }
    }

    // Notify SSE listeners that a rider has been assigned
    trackingStreamService.publishOrderStatus(
            order.getId(),
            order.getStatus().name(),
            order.getRiderId()
    );

    return toResponse(offer);
    }

    @Transactional
    public DispatchResultResponse declineOffer(UUID offerId, UUID actorRiderId, boolean isAdmin) {
        DispatchOfferEntity offer = offerRepository.findByIdForUpdate(offerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OFFER_NOT_FOUND", "Dispatch offer not found"));

        if (!isAdmin && !offer.getRiderId().equals(actorRiderId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Offer belongs to another rider");
        }

        if (offer.getStatus() != OfferStatus.OFFERED) {
            throw new ApiException(HttpStatus.CONFLICT, "OFFER_NOT_ACTIVE", "Offer is no longer active");
        }

        offer.setStatus(OfferStatus.DECLINED);
        offer.setRespondedAt(Instant.now());
        offerRepository.save(offer);

        return dispatchOrder(offer.getOrderId());
    }

    @Transactional
    public void releaseRiderCapacity(UUID riderId) {
        capacityRepository.findByIdForUpdate(riderId).ifPresent(cap -> {
            if (cap.getActiveOrders() > 0) {
                cap.setActiveOrders(cap.getActiveOrders() - 1);
                cap.setUpdatedAt(Instant.now());
                capacityRepository.save(cap);
            }
        });
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void scheduledSweepExpired() {
        sweepExpiredOffers();
    }

    @Transactional
    public SweepResponse sweepExpiredOffers() {
        Instant now = Instant.now();
        List<DispatchOfferEntity> expired = offerRepository.findByStatusAndExpiresAtBefore(OfferStatus.OFFERED, now);
        Set<UUID> ordersToFailover = new LinkedHashSet<>();

        for (DispatchOfferEntity offer : expired) {
            offer.setStatus(OfferStatus.EXPIRED);
            offer.setRespondedAt(now);
            offerRepository.save(offer);
            ordersToFailover.add(offer.getOrderId());
        }

        int created = 0;
        for (UUID orderId : ordersToFailover) {
            DispatchResultResponse res = dispatchOrder(orderId);
            if ("OFFER_CREATED".equals(res.status())) {
                created++;
            }
        }

        return new SweepResponse(expired.size(), created);
    }

    public OfferListResponse listOffersForOrder(UUID orderId) {
        List<OfferResponse> items = offerRepository.findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(this::toResponse)
                .toList();
        return new OfferListResponse(items);
    }

    private RiderCapacityEntity ensureCapacityRow(UUID riderId) {
        return capacityRepository.findById(riderId)
                .orElseGet(() -> capacityRepository.save(new RiderCapacityEntity(riderId, DEFAULT_MAX_CAPACITY)));
    }

    private OfferResponse toResponse(DispatchOfferEntity o) {
        return new OfferResponse(
                o.getId(),
                o.getOrderId(),
                o.getRiderId(),
                o.getStatus(),
                o.getDistanceKm(),
                o.getCreatedAt(),
                o.getExpiresAt(),
                o.getRespondedAt()
        );
    }

}