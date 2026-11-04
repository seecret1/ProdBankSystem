package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.dto.security.*;
import com.github.seecret1.cardservice.aop.CardOperationPinAspect;
import com.github.seecret1.cardservice.aop.VerifyCardOperationPin;
import com.github.seecret1.cardservice.controller.CardSecurityController;
import com.github.seecret1.cardservice.config.security.CardSecurityProperties;
import com.github.seecret1.cardservice.entity.*;
import com.github.seecret1.cardservice.entity.enums.*;
import com.github.seecret1.cardservice.exception.InvalidCardActionException;
import com.github.seecret1.cardservice.repository.*;
import com.github.seecret1.cardservice.service.impl.CardOperationPinVerifierImpl;
import com.github.seecret1.cardservice.service.impl.CardSecurityServiceImpl;
import com.github.seecret1.cardservice.utils.SecureTokenGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.github.seecret1.jwt_common.security.UserPrincipal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardSecurityServiceTest {

    @Mock CardRepository cardRepository;
    @Mock CardSecurityRepository securityRepository;
    @Mock CardOperationAuthorizationRepository authorizationRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock
    CardSecurityProperties cardSecurityProperties;
    @Mock SecureTokenGenerator secureTokenGenerator;
    @InjectMocks CardSecurityServiceImpl service;
    private CardOperationPinVerifier pinVerifier;

    private Card card;

    @BeforeEach
    void setUp() {
        card = Card.builder()
                .id("card-1")
                .userId("user-1")
                .invoiceId("invoice-1")
                .status(CardStatus.ACTIVE)
                .deleted(false)
                .build();
        lenient().when(cardSecurityProperties.getPinPepper()).thenReturn("pepper");
        lenient().when(cardSecurityProperties.getMaxPinAttempts()).thenReturn(3);
        lenient().when(cardSecurityProperties.getPinLockDuration()).thenReturn(Duration.ofDays(1));
        lenient().when(cardSecurityProperties.getAuthorizationTtl()).thenReturn(Duration.ofMinutes(1));
        lenient().when(cardSecurityProperties.getInternalApiKey()).thenReturn("internal-key");
        pinVerifier = new CardOperationPinVerifierImpl(
                cardSecurityProperties, cardRepository, securityRepository, passwordEncoder);
    }

    @Test
    void storesOnlyEncodedPin() {
        when(cardRepository.findById("card-1")).thenReturn(Optional.of(card));
        when(securityRepository.findByCardIdForUpdate("card-1")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("1234pepper")).thenReturn("encoded-pin");
        when(securityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.setPin("card-1", "user-1", "1234");

        assertThat(response.pinConfigured()).isTrue();
        ArgumentCaptor<CardSecurity> captor = ArgumentCaptor.forClass(CardSecurity.class);
        verify(securityRepository).save(captor.capture());
        assertThat(captor.getValue().getPinHash()).isEqualTo("encoded-pin");
        assertThat(captor.getValue().getPinHash()).doesNotContain("1234");
    }

    @Test
    void rejectsProtectionBeforePinIsConfigured() {
        when(cardRepository.findById("card-1")).thenReturn(Optional.of(card));
        when(securityRepository.findByCardId("card-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSettings(
                "card-1", "user-1", new CardSecuritySettingsRequest(true)))
                .isInstanceOf(InvalidCardActionException.class)
                .hasMessageContaining("Set a PIN");
    }

    @Test
    void withdrawalAlwaysRequiresConfiguredPin() {
        when(cardRepository.findById("card-1")).thenReturn(Optional.of(card));
        when(securityRepository.findByCardIdForUpdate("card-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pinVerifier.verify(
                "card-1",
                "user-1",
                new CardAuthorizationRequest(
                        CardOperationType.WITHDRAWAL,
                        new BigDecimal("100.00"),
                        "RUB",
                        "1234"
                )
        ))
                .isInstanceOf(InvalidCardActionException.class)
                .hasMessageContaining("Set a PIN");
    }

    @Test
    void authorizationIsBoundAndConsumedOnlyOnce() throws Exception {
        CardSecurity security = CardSecurity.builder()
                .cardId("card-1")
                .pinHash("encoded-pin")
                .updatedAt(Instant.now())
                .build();
        when(cardRepository.findById("card-1")).thenReturn(Optional.of(card));
        when(securityRepository.findByCardIdForUpdate("card-1")).thenReturn(Optional.of(security));
        when(passwordEncoder.matches("1234pepper", "encoded-pin")).thenReturn(true);
        when(securityRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(authorizationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(secureTokenGenerator.generate()).thenReturn("secure-random-token");

        CardAuthorizationRequest request = new CardAuthorizationRequest(
                CardOperationType.WITHDRAWAL, new BigDecimal("100.00"), "RUB", "1234");
        UserPrincipal principal = new UserPrincipal(
                "user@example.com", "password", List.of(), "user-1", "user@example.com", "ROLE_USER");
        VerifyCardOperationPin rule = CardSecurityController.class
                .getMethod("authorize", String.class, UserPrincipal.class, CardAuthorizationRequest.class)
                .getAnnotation(VerifyCardOperationPin.class);
        assertThat(rule).isNotNull();
        new CardOperationPinAspect(pinVerifier).verify(rule, "card-1", principal, request);
        CardAuthorizationResponse issued = service.authorize("card-1", "user-1", request);

        ArgumentCaptor<CardOperationAuthorization> captor = ArgumentCaptor.forClass(CardOperationAuthorization.class);
        verify(authorizationRepository).save(captor.capture());
        CardOperationAuthorization stored = captor.getValue();
        assertThat(stored.getTokenHash()).isNotEqualTo(issued.token());

        when(authorizationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(stored));
        var consumed = service.consume("internal-key", new ConsumeCardAuthorizationRequest(
                issued.token(), "user-1", CardOperationType.WITHDRAWAL, new BigDecimal("100.00"), "RUB"));
        assertThat(consumed.invoiceId()).isEqualTo("invoice-1");

        assertThatThrownBy(() -> service.consume("internal-key", new ConsumeCardAuthorizationRequest(
                issued.token(), "user-1", CardOperationType.WITHDRAWAL, new BigDecimal("100.00"), "RUB")))
                .isInstanceOf(InvalidCardActionException.class)
                .hasMessageContaining("already used");
    }
}
