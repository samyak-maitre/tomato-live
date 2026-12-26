package com.tomatolive.payments;

import com.tomatolive.config.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {

    private static final long MAX_SKEW_SECONDS = 300;

    private final String secret;

    public WebhookSignatureVerifier(@Value("${app.payment.webhook-secret}") String secret) {
        this.secret = secret;
    }

    public void verify(String signatureHeader, String rawBody) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "Missing X-Signature header");
        }

        String timestampPart = null;
        String v1Part = null;

        for (String token : signatureHeader.split(",")) {
            String trimmed = token.trim();
            if (trimmed.startsWith("t=")) {
                timestampPart = trimmed.substring(2);
            } else if (trimmed.startsWith("v1=")) {
                v1Part = trimmed.substring(3);
            }
        }

        if (timestampPart == null || v1Part == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "Malformed X-Signature header");
        }

        long timestamp;
        try {
            timestamp = Long.parseLong(timestampPart);
        } catch (NumberFormatException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "Invalid signature timestamp");
        }

        long now = Instant.now().getEpochSecond();
        if (Math.abs(now - timestamp) > MAX_SKEW_SECONDS) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "STALE_SIGNATURE", "Webhook timestamp outside allowed window");
        }

        String signedPayload = timestamp + "." + rawBody;
        String expectedHex = hmacSha256Hex(secret, signedPayload);

        byte[] expectedBytes = expectedHex.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = v1Part.toLowerCase().getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE", "HMAC signature mismatch");
        }
    }

    private String hmacSha256Hex(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", ex);
        }
    }
}