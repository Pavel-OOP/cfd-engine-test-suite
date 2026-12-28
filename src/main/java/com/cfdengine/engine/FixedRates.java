package com.cfdengine.engine;

import com.cfdengine.model.Quote;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;

/** Immutable rates keyed by pair, e.g. "EURUSD". */
public class FixedRates implements RateSource {

    private final Map<String, Quote> rates;

    public FixedRates(Map<String, Quote> rates) {
        this.rates = Map.copyOf(rates);
    }

    @Override
    public Optional<Quote> rate(Currency account, Currency other) {
        return Optional.ofNullable(rates.get(account.getCurrencyCode() + other.getCurrencyCode()));
    }
}
