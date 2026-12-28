package com.cfdengine.engine;

import com.cfdengine.config.InstrumentConfig;
import com.cfdengine.model.Position;
import com.cfdengine.model.Quote;
import com.cfdengine.model.enums.Direction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** EUR account, leverage 30, 1 lot of 100,000. */
class CurrencyConversionTest {

    private static final Currency EUR = Currency.getInstance("EUR");

    private final MarginCalculator marginCalculator = new MarginCalculator();
    private final PnLCalculator pnlCalculator = new PnLCalculator();

    private static Quote quote(String bid, String ask) {
        return new Quote(new BigDecimal(bid), new BigDecimal(ask), Instant.EPOCH);
    }

    private static CurrencyConverter converter(String eurJpyBid, String eurJpyAsk) {
        return new CurrencyConverter(new FixedRates(Map.of(
                "EURUSD", quote("1.1000", "1.1002"),
                "EURJPY", quote(eurJpyBid, eurJpyAsk),
                "EURGBP", quote("0.8500", "0.8502"))));
    }

    private static InstrumentConfig instrument(String symbol) {
        return new InstrumentConfig(symbol,
                Currency.getInstance(symbol.substring(0, 3)),
                Currency.getInstance(symbol.substring(3)),
                new BigDecimal("0.02"), 100000,
                new BigDecimal("0.01"), new BigDecimal("100"),
                new BigDecimal("0.01"), 30);
    }

    private BigDecimal pnl(Direction direction, String symbol, String entry,
                           Quote current, CurrencyConverter converter) {
        InstrumentConfig config = instrument(symbol);
        Position position = new Position(direction, BigDecimal.ONE, symbol,
                new BigDecimal(entry), config.getContractSize(), BigDecimal.ZERO);
        return pnlCalculator.unrealisedPnL(
                position, current, config.getQuoteCurrency(), EUR, converter);
    }

    @ParameterizedTest(name = "{0} margin = {1}")
    @DisplayName("margin is in base currency, converted at bid, rounded up once")
    @CsvSource({
            "EURUSD, 3333.34",
            "USDJPY, 3030.31",
            "GBPUSD, 3921.57"   // rounding before and after conversion would give 3921.58
    })
    void requiredMargin(String symbol, BigDecimal expected) {
        assertEquals(expected, marginCalculator.requiredMargin(
                BigDecimal.ONE, instrument(symbol), EUR, 30, converter("165.00", "165.03")));
    }

    @ParameterizedTest(name = "{0} entry {1} = {4}")
    @DisplayName("long P&L: profit converts at ask, loss at bid")
    @CsvSource({
            "EURUSD, 1.0980, 1.1000, 1.1002, 181.79",
            "EURUSD, 1.1020, 1.1000, 1.1002, -181.82",
            "USDJPY, 149.80, 150.00, 150.02, 121.19",
            "USDJPY, 150.20, 150.00, 150.02, -121.21"
    })
    void longPnL(String symbol, String entry, String bid, String ask, BigDecimal expected) {
        assertEquals(expected, pnl(Direction.BUY, symbol, entry,
                quote(bid, ask), converter("165.00", "165.03")));
    }

    @Test
    @DisplayName("same JPY loss costs more EUR when EURJPY falls")
    void longLoss_atMovedRate() {
        assertEquals(new BigDecimal("-125.00"), pnl(Direction.BUY, "USDJPY", "150.20",
                quote("150.00", "150.02"), converter("160.00", "160.03")));
    }

    @Test
    @DisplayName("short is valued at ask: 0.18 * 100000 / 165.03 = 109.07")
    void shortProfit_valuedAtAsk() {
        assertEquals(new BigDecimal("109.07"), pnl(Direction.SELL, "USDJPY", "150.20",
                quote("150.00", "150.02"), converter("165.00", "165.03")));
    }
}
