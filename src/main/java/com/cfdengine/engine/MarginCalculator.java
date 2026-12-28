package com.cfdengine.engine;
import java.math.RoundingMode;
import java.util.Optional;
import java.math.BigDecimal;
import java.util.Currency;
import com.cfdengine.config.InstrumentConfig;

public class MarginCalculator {

    public BigDecimal requiredMargin(
            BigDecimal lots, InstrumentConfig config,
            Currency accountCurrency, int leverage, CurrencyConverter converter) {
        BigDecimal divisor = BigDecimal.valueOf(leverage)
                .multiply(converter.debitRate(accountCurrency, config.getBaseCurrency()));
        return lots.multiply(BigDecimal.valueOf(config.getContractSize()))
                .divide(divisor, 2, RoundingMode.CEILING);
    }

    public BigDecimal freeMargin(
            BigDecimal equity, BigDecimal usedMargin) {
        return equity.subtract(usedMargin);
    }

    public Optional<BigDecimal> marginLevel(BigDecimal equity, BigDecimal usedMargin) {
    if (usedMargin.signum() == 0) {
        return Optional.empty();
    }
    return Optional.of(equity.multiply(BigDecimal.valueOf(100))
            .divide(usedMargin, 2, RoundingMode.HALF_UP));
    }
}
