package com.github.seecret1.cardservice.utils;

import com.github.seecret1.cardservice.entity.Card;
import lombok.experimental.UtilityClass;
import org.springframework.security.access.AccessDeniedException;

import java.util.Objects;

@UtilityClass
public class AuthUtils {

    public void requireOwnedCard(Card card, String userId) {
        if (!Objects.equals(card.getUserId(), userId)) {
            throw new AccessDeniedException("Card does not belong to the current user");
        }
    }
}
