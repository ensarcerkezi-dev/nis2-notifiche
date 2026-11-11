package it.cwbi.nis2.domain;

import java.math.BigDecimal;

/** Operatori di confronto ammessi nelle condizioni delle regole di significativita'. */
public enum Operator {
    GT(">"), GTE(">="), LT("<"), LTE("<="), EQ("=");

    private final String symbol;

    Operator(String symbol) { this.symbol = symbol; }

    public String symbol() { return symbol; }

    public boolean test(BigDecimal value, BigDecimal threshold) {
        int cmp = value.compareTo(threshold);
        return switch (this) {
            case GT -> cmp > 0;
            case GTE -> cmp >= 0;
            case LT -> cmp < 0;
            case LTE -> cmp <= 0;
            case EQ -> cmp == 0;
        };
    }
}
