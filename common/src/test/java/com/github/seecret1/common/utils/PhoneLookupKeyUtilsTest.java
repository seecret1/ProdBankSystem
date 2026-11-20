package com.github.seecret1.common.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneLookupKeyUtilsTest {

    private static final String SECRET = "test-recipient-phone-hmac-secret-123456789";

    @Test
    void createsSameKeyForEquivalentRussianPhoneFormats() {
        assertThat(PhoneLookupKeyUtils.create("+7 (999) 123-45-67", SECRET))
                .isEqualTo(PhoneLookupKeyUtils.create("89991234567", SECRET));
    }

    @Test
    void rejectsInvalidPhone() {
        assertThatThrownBy(() -> PhoneLookupKeyUtils.create("123", SECRET))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid phone number");
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> PhoneLookupKeyUtils.create("89991234567", "short"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 32 characters");
    }
}
