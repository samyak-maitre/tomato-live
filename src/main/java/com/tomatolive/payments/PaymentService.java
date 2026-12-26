package com.tomatolive.payments;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomatolive.config.ApiException;
import com.tomatolive.orders.OrderEntity;
import com.tomatolive.orders.OrderRepository;
import com.tomatolive.orders.OrderStatus;
import com.tomatolive.payments.PaymentDtos.PaymentWebhookRequest;
import com.tomatolive.payments.PaymentDtos.WebhookAckResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final WebhookSignatureVerifier signatureVerifier;
    private final ProcessedWebhookEventRepository eventRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    public PaymentService(
            WebhookSignatureVerifier signatureVerifier,
            ProcessedWebhookEventRepository eventRepository,
            OrderRepository orderRepository,
            ObjectMapper objectMapper
    ) {
        this.signatureVerifier = signatureVerifier;
        this.eventRepository = eventRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WebhookAckResponse handleWebhook(String signatureHeader, String rawBody) {
        signatureVerifier.verify(signatureHeader, rawBody);

        PaymentWebhookRequest payload;
        try {
            payload = objectMapper.readValue(rawBody, PaymentWebhookRequest.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYLOAD", "Malformed webhook JSON body");
        }

        if (eventRepository.existsById(payload.id())) {
            return new WebhookAckResponse("duplicate", payload.id(), payload.data().orderId());
        }

        try {
            eventRepository.saveAndFlush(new ProcessedWebhookEventEntity(payload.id(), payload.type()));
        } catch (DataIntegrityViolationException ex) {
            return new WebhookAckResponse("duplicate", payload.id(), payload.data().orderId());
        }

        OrderEntity order = orderRepository.findById(payload.data().orderId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found for payment"));

        if ("payment.succeeded".equals(payload.type())) {
            if (order.getStatus() != OrderStatus.CANCELLED) {
                order.setPaymentSucceeded(true);
                orderRepository.save(order);
            }
            return new WebhookAckResponse("processed", payload.id(), order.getId());
        }

        return new WebhookAckResponse("ignored", payload.id(), order.getId());
    }
}
