package com.github.seecret1.common.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardLookupKeyUtilsTest {

    private static final String SECRET = "test-recipient-card-hmac-secret-1234567890";

    @Test
    void createsSameKeyForEquivalentCardFormats() {
        assertThat(CardLookupKeyUtils.create("2200 0000 0000 0004", SECRET))
                .isEqualTo(CardLookupKeyUtils.create("2200000000000004", SECRET));
    }

    @Test
    void rejectsInvalidCardNumber() {
        assertThatThrownBy(() -> CardLookupKeyUtils.create("123", SECRET))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid card number");
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> CardLookupKeyUtils.create("2200000000000004", "short"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 32 characters");
    }
}
