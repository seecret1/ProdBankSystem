package com.github.seecret1.cardservice.service.generator;

import com.github.seecret1.cardservice.config.custom.CardNumberGenerateProperties;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.exception.CardNumberGenerateException;
import com.github.seecret1.cardservice.repository.CardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CardNumberGenerator {

    private final CardRepository cardRepository;

    private final CardNumberGenerateProperties cardNumberGenerateProperties;

    @Transactional
    public String generate(PaymentSystem paymentSystem) {
        long sequenceValue = cardRepository.nextCardNumberSequenceValue();
        String prefix = cardNumberGenerateProperties.getPrefixByPaymentSystem(paymentSystem);
        int accountPartLength =
                cardNumberGenerateProperties.getPanLengthByPaymentSystem(paymentSystem) -
                        prefix.length() - 1;
        if (accountPartLength < 1) {
            throw new CardNumberGenerateException("Invalid PAN length or prefix for payment system: " + paymentSystem);
        }
        String accountPart = String.format("%0" + accountPartLength + "d", sequenceValue);

        if (accountPart.length() > accountPartLength) {
            throw new CardNumberGenerateException("Card number sequence is exhausted for payment system: " + paymentSystem);
        }

        String numberWithoutCheckDigit = prefix + accountPart;
        return numberWithoutCheckDigit + calculateLuhnCheckDigit(numberWithoutCheckDigit);
    }

    private int calculateLuhnCheckDigit(String numberWithoutCheckDigit) {
        int sum = 0;
        boolean doubleDigit = true;

        for (int index = numberWithoutCheckDigit.length() - 1; index >= 0; index--) {
            int digit = numberWithoutCheckDigit.charAt(index) - '0';

            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }

            sum += digit;
            doubleDigit = !doubleDigit;
        }

        return (10 - sum % 10) % 10;
    }
}
