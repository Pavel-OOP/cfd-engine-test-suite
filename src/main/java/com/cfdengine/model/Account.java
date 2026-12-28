package com.cfdengine.model;

import java.math.BigDecimal;
import java.util.Currency;

public class Account {

    private BigDecimal balance;
    private BigDecimal usedMargin;
    private final Currency currency;
    private final int maxLeverage;

    public Account(BigDecimal balance, Currency currency, int maxLeverage) {
        this.balance = balance;
        this.currency = currency;
        this.maxLeverage = maxLeverage;
        this.usedMargin = BigDecimal.ZERO;
    }

    public BigDecimal getBalance() { return balance; }
    public Currency getCurrency() { return currency; }
    public BigDecimal getUsedMargin() { return usedMargin; }
    public int getMaxLeverage() { return maxLeverage; }

    public void addToBalance(BigDecimal amount) {
        this.balance = this.balance.add(amount);
    }

    public void lockMargin(BigDecimal margin) {
        this.usedMargin = this.usedMargin.add(margin);
    }

    public void releaseMargin(BigDecimal margin) {
        this.usedMargin = this.usedMargin.subtract(margin);
    }
}