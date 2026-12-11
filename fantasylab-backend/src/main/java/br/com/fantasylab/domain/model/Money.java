package br.com.fantasylab.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Helpers for FantasyCoins (FC$) and points arithmetic. All values use 2 decimal places. */
public final class Money {

    public static final int SCALE = 2;
    public static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE, ROUNDING);
    public static final BigDecimal INITIAL_BUDGET = new BigDecimal("100.00");

    private Money() {
    }

    public static BigDecimal of(String value) {
        return new BigDecimal(value).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, ROUNDING);
    }

    public static BigDecimal scale(BigDecimal value) {
        return value == null ? ZERO : value.setScale(SCALE, ROUNDING);
    }
}
