package com.tomatolive.payments;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public class PaymentDtos {

    public record PaymentData(
            @NotNull @JsonProperty("order_id") UUID orderId,
            @NotNull BigDecimal amount
    ) {}

    public record PaymentWebhookRequest(
            @NotBlank String id,
            @NotBlank String type,
            @Valid @NotNull PaymentData data
    ) {}

    public record WebhookAckResponse(
            String status,
            @JsonProperty("event_id") String eventId,
            @JsonProperty("order_id") UUID orderId
    ) {}
}