package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.Money;

import java.math.BigDecimal;

/**
 * FantasyLab price rule:
 * <pre>
 * variation = (roundPoints - previousAverage) x 0.20
 * newPrice  = currentPrice + variation
 * </pre>
 * The variation is limited to 20% of the previous price, the minimum price is FC$ 1.00
 * and values are rounded to two decimals.
 */
public class ValuationPolicy {

    public static final BigDecimal FACTOR = new BigDecimal("0.20");
    public static final BigDecimal MAX_VARIATION_RATE = new BigDecimal("0.20");
    public static final BigDecimal MIN_PRICE = new BigDecimal("1.00");

    public BigDecimal newPrice(BigDecimal currentPrice, BigDecimal previousAverage, BigDecimal roundPoints) {
        BigDecimal variation = roundPoints.subtract(previousAverage).multiply(FACTOR);
        BigDecimal cap = currentPrice.multiply(MAX_VARIATION_RATE);
        if (variation.compareTo(cap) > 0) {
            variation = cap;
        } else if (variation.compareTo(cap.negate()) < 0) {
            variation = cap.negate();
        }
        BigDecimal result = currentPrice.add(variation);
        if (result.compareTo(MIN_PRICE) < 0) {
            result = MIN_PRICE;
        }
        return Money.scale(result);
    }
}
