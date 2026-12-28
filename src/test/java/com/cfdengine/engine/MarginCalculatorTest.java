package com.cfdengine.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import com.cfdengine.config.InstrumentConfig;
import com.cfdengine.model.Quote;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class MarginCalculatorTest {

    private MarginCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new MarginCalculator();
    }

    // EUR account, EURUSD 1.1000/1.1002, contract size 100,000
    private BigDecimal requiredMargin(String symbol, BigDecimal lots, int leverage) {
        InstrumentConfig config = new InstrumentConfig(symbol,
                Currency.getInstance(symbol.substring(0, 3)),
                Currency.getInstance(symbol.substring(3)),
                new BigDecimal("0.00020"), 100000,
                new BigDecimal("0.01"), new BigDecimal("100"),
                new BigDecimal("0.0001"), 30);
        CurrencyConverter converter = new CurrencyConverter(new FixedRates(Map.of("EURUSD",
                new Quote(new BigDecimal("1.1000"), new BigDecimal("1.1002"), Instant.EPOCH))));
        return calculator.requiredMargin(
                lots, config, Currency.getInstance("EUR"), leverage, converter);
    }

    @Test
    @DisplayName("1 lot EURUSD, leverage 1:30 = 3333.34")
    void requiredMargin_oneLotEurusd() {
        BigDecimal result = requiredMargin("EURUSD", new BigDecimal("1"), 30);
        assertEquals(new BigDecimal("3333.34"), result);
    }

    @Test
    @DisplayName("0.01 micro lot precision check")
    void requiredMargin_microLot() {
        BigDecimal result = requiredMargin("EURUSD", new BigDecimal("0.01"), 30);
        assertEquals(new BigDecimal("33.34"), result);
    }

    @Test
    @DisplayName("free margin = equity - used margin")
    void freeMargin_basic() {
        BigDecimal result = calculator.freeMargin(
                new BigDecimal("10000"),
                new BigDecimal("3683.34")
        );
        assertEquals(new BigDecimal("6316.66"), result);
    }

    @Test
    @DisplayName("margin level 150% when equity is 1.5x used margin")
    void marginLevel_healthy() {
        Optional<BigDecimal> result = calculator.marginLevel( 
                new BigDecimal("6000"),   // equity
                new BigDecimal("4000")    // used margin
        );
        // (6000 / 4000) * 100 = 150.00
        assertEquals(Optional.of(new BigDecimal("150.00")), result);
    }

    @Test
    @DisplayName("margin level is undefined with no used margin")
    void marginLevel_noPositions() {
        Optional<BigDecimal> result = calculator.marginLevel(
                new BigDecimal("10000"),
                BigDecimal.ZERO
        );
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("negative free margin after large loss")
    void freeMargin_negative() {
        BigDecimal result = calculator.freeMargin(
                new BigDecimal("2000"),    // equity dropped due to losses
                new BigDecimal("3683.33")  // margin still locked
        );
        // 2000 - 3683.33 = -1683.33
        assertEquals(new BigDecimal("-1683.33"), result);
    }

    @ParameterizedTest
    @DisplayName("required margin across various instruments and leverage")
    @CsvSource({
            "EURUSD, 1,    30,  3333.34",
            "EURUSD, 0.01, 30,  33.34",
            "EURUSD, 1,    100, 1000.00",
            "USDJPY, 0.5,  20,  2272.73"
    })
    void requiredMargin_variousInputs(
            String symbol, BigDecimal lots, int leverage, BigDecimal expected) {
        BigDecimal result = requiredMargin(symbol, lots, leverage);
        assertEquals(expected, result);
    }
}