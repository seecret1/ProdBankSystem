package com.github.seecret1.cardservice.dto.request;

import com.github.seecret1.cardservice.dto.address.AddressRequest;
import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CardRequestValidationTest {

    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidatorFactory() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidDigitalCardRequestWithoutDelivery() {
        CardRequest request = request(CardType.DEBIT, CardReceivingMethod.DIGITAL, null);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRequireDeliveryDetailsForCourierCard() {
        CardRequest request = request(CardType.DEBIT, CardReceivingMethod.DELIVERY_COURIER, null);

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("deliveryRequestValid");
    }

    @Test
    void shouldValidateNestedDeliveryAddress() {
        CardDeliveryRequest delivery = new CardDeliveryRequest(
                Instant.now().plusSeconds(3600),
                new AddressRequest("", "123456", "Moscow", "ru")
        );
        CardRequest request = request(CardType.DEBIT_PERSONAL, CardReceivingMethod.OFFICE, delivery);

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("cardDeliveryRequest.address.address", "cardDeliveryRequest.address.countryCode");
    }

    @Test
    void shouldRejectMissingBalanceAndInvalidCurrency() {
        CardRequest request = new CardRequest(
                CardType.DEBIT,
                PaymentSystem.MIR,
                "rub",
                null,
                CardReceivingMethod.DIGITAL,
                null,
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("currency", "balance");
    }

    private CardRequest request(
            CardType type,
            CardReceivingMethod receivingMethod,
            CardDeliveryRequest deliveryRequest
    ) {
        return new CardRequest(
                type,
                PaymentSystem.MIR,
                "RUB",
                BigDecimal.ZERO,
                receivingMethod,
                deliveryRequest,
                null
        );
    }
}
