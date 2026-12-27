package com.tomatolive.orders;

import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PLACED,
    ACCEPTED,
    PREPARING,
    DISPATCHING,
    ASSIGNED,
    READY,
    PICKED_UP,
    DELIVERED,
    CANCELLED;


    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = Map.of(
            PLACED, Set.of(ACCEPTED, CANCELLED),
            ACCEPTED, Set.of(PREPARING, READY, DISPATCHING, CANCELLED),
            PREPARING, Set.of(READY, DISPATCHING, CANCELLED),
            DISPATCHING, Set.of(ASSIGNED, CANCELLED),
            ASSIGNED, Set.of(PICKED_UP, CANCELLED),
            READY, Set.of(PICKED_UP, CANCELLED),
            PICKED_UP, Set.of(DELIVERED),
            DELIVERED, Set.of(),
            CANCELLED, Set.of()
    );

    public boolean canTransitionTo(OrderStatus next) {
        return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
    }
}