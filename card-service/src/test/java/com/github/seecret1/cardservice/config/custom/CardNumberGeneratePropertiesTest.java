package com.github.seecret1.cardservice.config.custom;

import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.exception.CardNumberGenerateException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardNumberGeneratePropertiesTest {

    @Test
    void shouldBindMirSettingsFromApplicationPropertyShape() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "app.cards.number-generate.MIR.prefix", "2200",
                "app.cards.number-generate.MIR.pan-length", "16"
        ));

        CardNumberGenerateProperties properties = new Binder(source)
                .bind("app.cards", Bindable.of(CardNumberGenerateProperties.class))
                .orElseThrow(() -> new AssertionError("Card number properties were not bound"));

        assertThat(properties.getPrefixByPaymentSystem(PaymentSystem.MIR)).isEqualTo("2200");
        assertThat(properties.getPanLengthByPaymentSystem(PaymentSystem.MIR)).isEqualTo(16);
    }

    @Test
    void shouldReportMissingPaymentSystemSettings() {
        CardNumberGenerateProperties properties = new CardNumberGenerateProperties();

        assertThatThrownBy(() -> properties.getPrefixByPaymentSystem(PaymentSystem.MIR))
                .isInstanceOf(CardNumberGenerateException.class)
                .hasMessageContaining("MIR");
    }

    @Test
    void shouldRejectNonNumericPrefix() {
        CardNumberGenerateProperties properties = bind("22A0", "16");

        assertThatThrownBy(() -> properties.getPrefixByPaymentSystem(PaymentSystem.MIR))
                .isInstanceOf(CardNumberGenerateException.class)
                .hasMessageContaining("only digits");
    }

    @Test
    void shouldRejectInvalidPanLength() {
        CardNumberGenerateProperties properties = bind("2200", "20");

        assertThatThrownBy(() -> properties.getPanLengthByPaymentSystem(PaymentSystem.MIR))
                .isInstanceOf(CardNumberGenerateException.class)
                .hasMessageContaining("between 12 and 19");
    }

    private CardNumberGenerateProperties bind(String prefix, String panLength) {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "app.cards.number-generate.MIR.prefix", prefix,
                "app.cards.number-generate.MIR.pan-length", panLength
        ));
        return new Binder(source)
                .bind("app.cards", Bindable.of(CardNumberGenerateProperties.class))
                .orElseThrow(() -> new AssertionError("Card number properties were not bound"));
    }
}
