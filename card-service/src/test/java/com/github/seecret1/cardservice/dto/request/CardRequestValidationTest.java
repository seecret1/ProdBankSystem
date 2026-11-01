package com.github.seecret1.cardservice.dto.request;

import com.github.seecret1.cardservice.dto.address.AddressRequest;
import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class CardRequestValidationTest {

    private static ValidatorFactory validatorFactory;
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

    @ParameterizedTest(name = "{0} via {1}")
    @MethodSource("cardAndReceivingMethods")
    void shouldAcceptEverySupportedCardAndReceivingMethod(CardType type, CardReceivingMethod method) {
        CardDeliveryRequest delivery = method == CardReceivingMethod.DELIVERY_COURIER
                || type == CardType.DEBIT_PERSONAL
                ? validDelivery() : null;

        assertThat(validator.validate(request(type, method, delivery))).isEmpty();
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

    private static CardDeliveryRequest validDelivery() {
        return new CardDeliveryRequest(
                Instant.now().plusSeconds(3600),
                new AddressRequest("Street 1", "123456", "Moscow", "RUS")
        );
    }

    private static Stream<Arguments> cardAndReceivingMethods() {
        return Stream.of(CardType.values()).flatMap(type ->
                Stream.of(CardReceivingMethod.values()).map(method -> Arguments.of(type, method)));
    }
}
