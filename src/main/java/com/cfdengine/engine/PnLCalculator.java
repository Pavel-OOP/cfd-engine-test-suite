package com.cfdengine.engine;

import com.cfdengine.model.Position;
import com.cfdengine.model.Quote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

public class PnLCalculator {

    private BigDecimal pnlInQuoteCurrency(Position pos, Quote currentQuote) {
        BigDecimal exitPrice = pos.isLong()
                ? currentQuote.getBid()
                : currentQuote.getAsk();

        BigDecimal priceDiff = pos.isLong()
                ? exitPrice.subtract(pos.getEntryPrice())
                : pos.getEntryPrice().subtract(exitPrice);

        return priceDiff
                .multiply(pos.getSize())
                .multiply(BigDecimal.valueOf(pos.getContractSize()));
    }

    public BigDecimal unrealisedPnL(Position pos, Quote currentQuote,
                                    Currency quoteCurrency, Currency accountCurrency,
                                    CurrencyConverter converter) {
        BigDecimal pnl = pnlInQuoteCurrency(pos, currentQuote);
        BigDecimal rate = pnl.signum() >= 0
                ? converter.creditRate(accountCurrency, quoteCurrency)
                : converter.debitRate(accountCurrency, quoteCurrency);
        return pnl.divide(rate, 2, RoundingMode.HALF_UP);
    }
}
