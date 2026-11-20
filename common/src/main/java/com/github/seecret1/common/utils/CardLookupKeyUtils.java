package com.github.seecret1.common.utils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public final class CardLookupKeyUtils {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_LENGTH = 32;

    private CardLookupKeyUtils() {
    }

    public static String create(String cardNumber, String secret) {
        validateSecret(secret);
        String normalizedCardNumber = normalize(cardNumber);

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return HexFormat.of().formatHex(
                    mac.doFinal(normalizedCardNumber.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create card lookup key", exception);
        }
    }

    public static void validateSecret(String secret) {
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException(
                    "Recipient card HMAC secret must contain at least 32 characters"
            );
        }
    }

    private static String normalize(String cardNumber) {
        String normalized = cardNumber == null ? "" : cardNumber.replaceAll("\\D", "");
        if (normalized.length() < 12 || normalized.length() > 19) {
            throw new IllegalArgumentException("Invalid card number");
        }
        return normalized;
    }
}
