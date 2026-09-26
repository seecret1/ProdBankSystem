package com.github.seecret1.cardservice.config.custom;

import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.exception.CardNumberGenerateException;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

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
        CardNumberGenerate properties = numberGenerate == null ? null : numberGenerate.get(paymentSystem);
        if (properties == null) {
            throw new CardNumberGenerateException("Card number generation properties not found for payment system: " + paymentSystem);
        }
        return properties;
    }

    @Data
    public static class CardNumberGenerate {
        private String prefix;
        private Integer panLength;
    }
}
