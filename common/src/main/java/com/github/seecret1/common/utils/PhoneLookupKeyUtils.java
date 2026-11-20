package com.github.seecret1.common.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public final class PhoneLookupKeyUtils {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_LENGTH = 32;

    private PhoneLookupKeyUtils() {
    }

    public static String create(String phoneNumber, String secret) {
        validateSecret(secret);
        String normalizedPhone = normalize(phoneNumber);

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM
            ));
            return HexFormat.of().formatHex(
                    mac.doFinal(normalizedPhone.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create phone lookup key", exception);
        }
    }

    public static void validateSecret(String secret) {
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException(
                    "Recipient phone HMAC secret must contain at least 32 characters"
            );
        }
    }

    private static String normalize(String phoneNumber) {
        String normalized = phoneNumber == null ? "" : phoneNumber.replaceAll("\\D", "");
        if (normalized.length() == 10) {
            normalized = "7" + normalized;
        }
        if (normalized.length() == 11 && normalized.startsWith("8")) {
            normalized = "7" + normalized.substring(1);
        }
        if (normalized.length() < 10 || normalized.length() > 15) {
            throw new IllegalArgumentException("Invalid phone number");
        }
        return normalized;
    }
}
