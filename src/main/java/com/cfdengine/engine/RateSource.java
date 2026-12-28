package com.cfdengine.engine;

import com.cfdengine.model.Quote;
import java.util.Currency;
import java.util.Optional;

/** Supplies the current ACCOUNT/OTHER rate. Fixed today; a live price stream can implement it later. */
@FunctionalInterface
public interface RateSource {

    Optional<Quote> rate(Currency account, Currency other);
}
