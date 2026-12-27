package com.tomatolive.tracking;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class TrackingStreamService {

    private static final long EMITTER_TIMEOUT_MS = 10 * 60 * 1000L;

    private final Map<UUID, CopyOnWriteArrayList<SseEmitter>> emittersByOrder = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID orderId, String initialStatus, UUID riderId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        emittersByOrder.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> removeEmitter(orderId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());

        sendEvent(emitter, "connected", Map.of(
                "order_id", orderId,
                "status", initialStatus,
                "rider_id", riderId != null ? riderId : "",
                "timestamp", Instant.now().toString()
        ));

        return emitter;
    }

    public void publishOrderStatus(UUID orderId, String status, UUID riderId) {
        broadcast(orderId, "order_status", Map.of(
                "order_id", orderId,
                "status", status,
                "rider_id", riderId != null ? riderId : "",
                "timestamp", Instant.now().toString()
        ));
    }

    public void publishRiderLocation(UUID orderId, UUID riderId, double lat, double lng, Double heading, Double speed) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("order_id", orderId);
        payload.put("rider_id", riderId);
        payload.put("lat", lat);
        payload.put("lng", lng);
        if (heading != null) payload.put("heading", heading);
        if (speed != null) payload.put("speed", speed);
        payload.put("timestamp", Instant.now().toString());
        broadcast(orderId, "rider_location", payload);
    }

    private void broadcast(UUID orderId, String eventName, Map<String, Object> payload) {
        List<SseEmitter> emitters = emittersByOrder.get(orderId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            if (!sendEvent(emitter, eventName, payload)) {
                dead.add(emitter);
            }
        }
        if (!dead.isEmpty()) {
            emitters.removeAll(dead);
        }
    }

    private boolean sendEvent(SseEmitter emitter, String eventName, Object data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
            return true;
        } catch (IOException | IllegalStateException ex) {
            return false;
        }
    }

    private void removeEmitter(UUID orderId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByOrder.get(orderId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                emittersByOrder.remove(orderId, emitters);
            }
        }
    }
}