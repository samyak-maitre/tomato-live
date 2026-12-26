package com.tomatolive.payments;

import com.tomatolive.payments.PaymentDtos.WebhookAckResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final PaymentService paymentService;

    public PaymentWebhookController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/webhook")
    public WebhookAckResponse receiveWebhook(
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody String rawBody
    ) {
        return paymentService.handleWebhook(signature, rawBody);
    }
}