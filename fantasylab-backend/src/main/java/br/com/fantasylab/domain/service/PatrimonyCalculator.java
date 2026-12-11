package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.model.Money;

import java.math.BigDecimal;
import java.util.Collection;

/**
 * Patrimony = available balance + current value of hired players. Prices are always read
 * from the player's current price, so a price change is never counted twice.
 */
public class PatrimonyCalculator {

    public BigDecimal patrimony(BigDecimal balance, Collection<BigDecimal> currentPlayerPrices) {
        BigDecimal total = balance;
        for (BigDecimal price : currentPlayerPrices) {
            total = total.add(price);
        }
        return Money.scale(total);
    }
}
