package com.tomatolive.orders;

import java.util.UUID;

@FunctionalInterface
public interface DispatchTrigger {
    void onOrderReady(UUID orderId);
}