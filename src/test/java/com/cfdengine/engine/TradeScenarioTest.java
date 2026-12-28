package com.cfdengine.engine;

import com.cfdengine.config.InstrumentConfig;
import com.cfdengine.model.Account;
import com.cfdengine.model.Position;
import com.cfdengine.model.Quote;
import com.cfdengine.model.enums.Direction;
import com.cfdengine.model.enums.PositionStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class TradeScenarioTest {

    private static final Currency EUR = Currency.getInstance("EUR");

    private final MarginCalculator marginCalculator = new MarginCalculator();
    private final PnLCalculator pnlCalculator = new PnLCalculator();
    private final InstrumentConfig usdJpy = new InstrumentConfig(
            "USDJPY", Currency.getInstance("USD"), Currency.getInstance("JPY"),
            new BigDecimal("0.02"), 100000,
            new BigDecimal("0.01"), new BigDecimal("100"),
            new BigDecimal("0.01"), 30);
    private final Account account = new Account(new BigDecimal("10000.00"), EUR, 30);

    private static Quote quote(String bid, String ask) {
        return new Quote(new BigDecimal(bid), new BigDecimal(ask), Instant.EPOCH);
    }

    private static CurrencyConverter converter(String eurJpyBid, String eurJpyAsk) {
        return new CurrencyConverter(new FixedRates(Map.of(
                "EURUSD", quote("1.1000", "1.1002"),
                "EURJPY", quote(eurJpyBid, eurJpyAsk))));
    }

    /** Checks the account figures at one market state and returns the P&L. */
    private BigDecimal check(Position position, Quote current, CurrencyConverter converter,
                             String pnl, String equity, String freeMargin, String level) {
        BigDecimal actualPnl = pnlCalculator.unrealisedPnL(
                position, current, usdJpy.getQuoteCurrency(), account.getCurrency(), converter);
        BigDecimal actualEquity = account.getBalance().add(actualPnl);

        assertEquals(new BigDecimal(pnl), actualPnl);
        assertEquals(new BigDecimal(equity), actualEquity);
        assertEquals(new BigDecimal(freeMargin),
                marginCalculator.freeMargin(actualEquity, account.getUsedMargin()));
        assertEquals(Optional.of(new BigDecimal(level)),
                marginCalculator.marginLevel(actualEquity, account.getUsedMargin()));
        return actualPnl;
    }

    @Test
    @DisplayName("buy USDJPY on a EUR account, price moves, rate moves, close")
    void usdJpyRoundTrip() {
        CurrencyConverter atOpen = converter("165.00", "165.03");
        BigDecimal margin = marginCalculator.requiredMargin(
                BigDecimal.ONE, usdJpy, account.getCurrency(), account.getMaxLeverage(), atOpen);
        Position position = new Position(Direction.BUY, BigDecimal.ONE, "USDJPY",
                new BigDecimal("150.02"), usdJpy.getContractSize(), margin);
        account.lockMargin(position.getRequiredMargin());

        check(position, quote("150.00", "150.02"), atOpen,
                "-12.12", "9987.88", "6957.57", "329.60");
        check(position, quote("150.30", "150.32"), atOpen,
                "169.67", "10169.67", "7139.36", "335.60");
        BigDecimal finalPnl = check(position, quote("150.30", "150.32"), converter("160.00", "160.03"),
                "174.97", "10174.97", "7144.66", "335.77");
        BigDecimal equityBeforeClose = account.getBalance().add(finalPnl);

        account.addToBalance(finalPnl);
        account.releaseMargin(position.getRequiredMargin());
        position.setStatus(PositionStatus.CLOSED);

        assertEquals(new BigDecimal("10174.97"), account.getBalance());
        assertEquals(equityBeforeClose, account.getBalance());
        assertEquals(0, account.getUsedMargin().signum());
        assertEquals(Optional.empty(),
                marginCalculator.marginLevel(account.getBalance(), account.getUsedMargin()));
    }
}
