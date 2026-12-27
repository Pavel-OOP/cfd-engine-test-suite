package com.cfdengine.engine;
import java.math.RoundingMode;
import java.util.Optional;
import java.math.BigDecimal;

public class MarginCalculator {

    public BigDecimal requiredMargin(
            BigDecimal lotSize, int contractSize,
            BigDecimal price, int leverage) {
        return (lotSize.multiply(BigDecimal.valueOf(contractSize)).multiply(price)).divide(BigDecimal.valueOf(leverage), 2, RoundingMode.CEILING);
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
