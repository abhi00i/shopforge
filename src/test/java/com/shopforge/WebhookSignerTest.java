package com.shopforge;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopforge.payment.WebhookSigner;
import org.junit.jupiter.api.Test;

class WebhookSignerTest {
    @Test
    void acceptsOnlyCorrectSignature() {
        WebhookSigner signer = new WebhookSigner("test-webhook-secret");
        String body = "{\"providerRef\":\"x\",\"status\":\"SUCCEEDED\"}";
        assertThat(signer.isValid(body, signer.sign(body))).isTrue();
        assertThat(signer.isValid(body + " ", signer.sign(body))).isFalse();
        assertThat(signer.isValid(body, null)).isFalse();
    }

    @Test
    void blankSecretRejectsEverything() {
        WebhookSigner signer = new WebhookSigner("");
        assertThat(signer.isValid("{}", "abc")).isFalse();
    }
}
