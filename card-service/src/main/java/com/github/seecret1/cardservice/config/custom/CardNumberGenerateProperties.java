package com.github.seecret1.cardservice.config.custom;

import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.exception.CardNumberGenerateException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "app.cards")
public class CardNumberGenerateProperties {

    private Map<PaymentSystem, CardNumberGenerate> numberGenerate;

    public Integer getPanLengthByPaymentSystem(PaymentSystem paymentSystem) {
        return getProperties(paymentSystem).getPanLength();
    }

    public String getPrefixByPaymentSystem(PaymentSystem paymentSystem) {
        return getProperties(paymentSystem).getPrefix();
    }

    private CardNumberGenerate getProperties(PaymentSystem paymentSystem) {
        if (paymentSystem == null) {
            throw new CardNumberGenerateException("Payment system must be set for card number generation");
        }
        CardNumberGenerate properties = numberGenerate == null ? null : numberGenerate.get(paymentSystem);
        if (properties == null) {
            throw new CardNumberGenerateException("Card number generation properties not found for payment system: " + paymentSystem);
        }
        if (!StringUtils.hasText(properties.getPrefix()) || !properties.getPrefix().matches("\\d+")) {
            throw new CardNumberGenerateException("Card number prefix must contain only digits for payment system: " + paymentSystem);
        }
        if (properties.getPanLength() == null
                || properties.getPanLength() < 12
                || properties.getPanLength() > 19) {
            throw new CardNumberGenerateException("PAN length must be between 12 and 19 for payment system: " + paymentSystem);
        }
        if (properties.getPrefix().length() >= properties.getPanLength() - 1) {
            throw new CardNumberGenerateException("PAN length must leave space for an account number and check digit: " + paymentSystem);
        }
        return properties;
    }

    @Data
    public static class CardNumberGenerate {
        private String prefix;
        private Integer panLength;
    }
}
