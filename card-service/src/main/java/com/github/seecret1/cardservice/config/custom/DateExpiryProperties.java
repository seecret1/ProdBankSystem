package com.github.seecret1.cardservice.config.custom;

import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.exception.LimitException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "app.cards")
public class DateExpiryProperties {

    private Map<CardType, CardLimit> limits;

    private Integer limitMinAfterYears;

    public Integer getExpiryLimit(CardType cardType) {
        CardLimit limit = limits.get(cardType);
        if (limit == null) {
            throw new LimitException("Date Expiry limit!");
        }
        return limit.getYearExpiryLimit();
    }

    public Integer getExtendLimit(CardType cardType) {
        CardLimit limit = limits.get(cardType);
        if (limit == null) {
            throw new LimitException("Extend date limit!");
        }
        return limit.getYearExtendLimit();
    }

    @Data
    private static class CardLimit {
        private Integer yearExpiryLimit;
        private Integer yearExtendLimit;
    }
}
