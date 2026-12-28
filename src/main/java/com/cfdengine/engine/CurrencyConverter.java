package com.cfdengine.engine;

import com.cfdengine.model.Quote;
import java.math.BigDecimal;
import java.util.Currency;

/** Gives the ACCOUNT/OTHER rate to divide by: account amount = other amount / rate. */
public class CurrencyConverter {

    private final RateSource rates;

    public CurrencyConverter(RateSource rates) {
        this.rates = rates;
    }

    /** Divisor for profit: ask. */
    public BigDecimal creditRate(Currency account, Currency other) {
        return account.equals(other) ? BigDecimal.ONE : find(account, other).getAsk();
    }

    /** Divisor for loss and margin: bid. */
    public BigDecimal debitRate(Currency account, Currency other) {
        return account.equals(other) ? BigDecimal.ONE : find(account, other).getBid();
    }

    private Quote find(Currency account, Currency other) {
        return rates.rate(account, other).orElseThrow(() -> new IllegalStateException(
                "Missing rate: " + account.getCurrencyCode() + other.getCurrencyCode()));
    }
}
