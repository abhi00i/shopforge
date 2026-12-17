package com.shopforge.payment;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** HMAC-SHA256 signature check, the standard way providers authenticate webhooks. */
@Component
public class WebhookSigner {
    private final String secret;

    public WebhookSigner(@Value("${app.payment.webhook-secret}") String secret) { this.secret = secret; }

    public String sign(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean isValid(String body, String signature) {
        if (secret.isBlank() || signature == null) return false;
        return MessageDigest.isEqual(  // constant-time compare
                sign(body).getBytes(StandardCharsets.UTF_8), signature.trim().getBytes(StandardCharsets.UTF_8));
    }
}
