package com.github.seecret1.cardservice.utils;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecureTokenGeneratorTest {

    private final SecureTokenGenerator generator = new SecureTokenGenerator();

    @Test
    void generatesUniqueUrlSafeTokensWith256BitsOfRandomness() {
        String first = generator.generate();
        String second = generator.generate();

        assertThat(first)
                .hasSize(43)
                .matches("[A-Za-z0-9_-]{43}");
        assertThat(second).isNotEqualTo(first);
    }
}
