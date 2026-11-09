package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.config.custom.CardNumberGenerateProperties;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.exception.CardNumberGenerateException;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.service.generator.CardNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CardNumberGeneratorTest {

    private final CardRepository cardRepository = mock(CardRepository.class);
    private final CardNumberGenerateProperties properties = mock(CardNumberGenerateProperties.class);
    private final CardNumberGenerator generator = new CardNumberGenerator(cardRepository, properties);

    @BeforeEach
    void setUp() {
        when(properties.getPrefixByPaymentSystem(PaymentSystem.MIR)).thenReturn("2200");
        when(properties.getPanLengthByPaymentSystem(PaymentSystem.MIR)).thenReturn(16);
    }

    @Test
    void shouldGenerateMirCardNumber() {
        when(cardRepository.nextCardNumberSequenceValue()).thenReturn(1L);

        String number = generator.generate(PaymentSystem.MIR);

        assertThat(number).hasSize(16).startsWith("2200");
        assertThat(isLuhnValid(number)).isTrue();
    }

    @Test
    void shouldGenerateDifferentNumbersForDifferentSequenceValues() {
        when(cardRepository.nextCardNumberSequenceValue()).thenReturn(1L, 2L);

        String first = generator.generate(PaymentSystem.MIR);
        String second = generator.generate(PaymentSystem.MIR);

        assertThat(first).isNotEqualTo(second);
        assertThat(isLuhnValid(first)).isTrue();
        assertThat(isLuhnValid(second)).isTrue();
    }

    @Test
    void shouldRejectSequenceValueThatDoesNotFitPan() {
        when(cardRepository.nextCardNumberSequenceValue()).thenReturn(100_000_000_000L);

        assertThatThrownBy(() -> generator.generate(PaymentSystem.MIR))
                .isInstanceOf(CardNumberGenerateException.class)
                .hasMessageContaining("sequence is exhausted");
    }

    private boolean isLuhnValid(String number) {
        int sum = 0;
        boolean doubleDigit = false;

        for (int index = number.length() - 1; index >= 0; index--) {
            int digit = number.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }

        return sum % 10 == 0;
    }
}
