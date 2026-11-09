package com.github.seecret1.cardservice.utils;

import com.github.seecret1.cardservice.entity.Card;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthUtilsTest {

    @Test
    void acceptsCardOwner() {
        Card card = Card.builder().id("card-1").userId("user-1").build();

        AuthUtils.requireOwnedCard(card, "user-1");
    }

    @Test
    void rejectsDifferentOwner() {
        Card card = Card.builder().id("card-1").userId("user-2").build();

        assertThatThrownBy(() -> AuthUtils.requireOwnedCard(card, "user-1"))
                .isInstanceOf(AccessDeniedException.class);
    }
}
