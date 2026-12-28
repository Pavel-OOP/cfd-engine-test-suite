package com.cfdengine.engine;

import com.cfdengine.model.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CurrencyConverterTest {

    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency JPY = Currency.getInstance("JPY");

    private CurrencyConverter converter;

    @BeforeEach
    void setUp() {
        converter = new CurrencyConverter(new FixedRates(Map.of(
                "EURUSD", new Quote(new BigDecimal("1.1000"), new BigDecimal("1.1002"), Instant.EPOCH))));
    }

    @Test
    @DisplayName("profit divides by ask")
    void creditRate_isAsk() {
        assertEquals(new BigDecimal("1.1002"), converter.creditRate(EUR, USD));
    }

    @Test
    @DisplayName("loss and margin divide by bid")
    void debitRate_isBid() {
        assertEquals(new BigDecimal("1.1000"), converter.debitRate(EUR, USD));
    }

    @Test
    @DisplayName("same currency needs no rate and divides by 1")
    void sameCurrency_noConversion() {
        assertEquals(0, BigDecimal.ONE.compareTo(converter.creditRate(EUR, EUR)));
        assertEquals(0, BigDecimal.ONE.compareTo(converter.debitRate(EUR, EUR)));
    }

    @Test
    @DisplayName("missing rate throws and names the pair")
    void missingRate_throws() {
        IllegalStateException credit = assertThrows(IllegalStateException.class,
                () -> converter.creditRate(EUR, JPY));
        IllegalStateException debit = assertThrows(IllegalStateException.class,
                () -> converter.debitRate(EUR, JPY));
        assertTrue(credit.getMessage().contains("EURJPY"));
        assertTrue(debit.getMessage().contains("EURJPY"));
    }

    @Test
    @DisplayName("EURUSD is not inverted to serve USDEUR")
    void inversePair_throws() {
        assertThrows(IllegalStateException.class, () -> converter.debitRate(USD, EUR));
    }
}
