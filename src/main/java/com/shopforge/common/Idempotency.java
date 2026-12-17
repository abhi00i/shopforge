package com.shopforge.common;

import java.util.regex.Pattern;

public final class Idempotency {
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_.:-]{1,100}");

    private Idempotency() {}

    /** Validates the Idempotency-Key header (client-generated, e.g. a UUID). */
    public static String requireKey(String key) {
        if (key == null || !VALID.matcher(key.trim()).matches()) {
            throw ApiException.badRequest("Idempotency-Key header is required (1-100 chars: letters, digits, _ . : -)");
        }
        return key.trim();
    }
}
