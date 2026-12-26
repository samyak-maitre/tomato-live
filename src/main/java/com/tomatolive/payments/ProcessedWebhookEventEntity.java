package com.tomatolive.payments;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "processed_webhook_events",
        uniqueConstraints = @UniqueConstraint(name = "uk_webhook_event_id", columnNames = "eventId")
)
public class ProcessedWebhookEventEntity {

    @Id
    @Column(nullable = false, length = 255)
    private String eventId;

    @Column(nullable = false, length = 128)
    private String eventType;

    @Column(nullable = false)
    private Instant processedAt;

    public ProcessedWebhookEventEntity() {}

    public ProcessedWebhookEventEntity(String eventId, String eventType) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.processedAt = Instant.now();
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public Instant getProcessedAt() { return processedAt; }
}