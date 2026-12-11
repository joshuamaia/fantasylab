package br.com.fantasylab.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ValuationPolicyTest {

    private final ValuationPolicy policy = new ValuationPolicy();

    @Test
    @DisplayName("specification example: FC$ 10.00, average 5, round 12 -> FC$ 11.40")
    void specificationExample() {
        assertThat(policy.newPrice(new BigDecimal("10.00"), new BigDecimal("5"), new BigDecimal("12")))
                .isEqualByComparingTo("11.40");
    }

    @Test
    @DisplayName("devaluation when the round is below the average")
    void devaluation() {
        // (2 - 6) x 0.2 = -0.80
        assertThat(policy.newPrice(new BigDecimal("10.00"), new BigDecimal("6"), new BigDecimal("2")))
                .isEqualByComparingTo("9.20");
    }

    @Test
    @DisplayName("variation is limited to +20% of the previous price")
    void upperCap() {
        // (40 - 0) x 0.2 = 8.00, cap = 2.00
        assertThat(policy.newPrice(new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("40")))
                .isEqualByComparingTo("12.00");
    }

    @Test
    @DisplayName("variation is limited to -20% of the previous price")
    void lowerCap() {
        assertThat(policy.newPrice(new BigDecimal("10.00"), new BigDecimal("10"), new BigDecimal("-20")))
                .isEqualByComparingTo("8.00");
    }

    @Test
    @DisplayName("price never goes below FC$ 1.00")
    void minimumPrice() {
        assertThat(policy.newPrice(new BigDecimal("1.10"), new BigDecimal("8"), new BigDecimal("-5")))
                .isEqualByComparingTo("1.00");
    }

    @ParameterizedTest(name = "{0} / avg {1} / pts {2} -> {3}")
    @CsvSource({"7.30, 3.33, 4.10, 7.45", "5.00, 5.00, 5.00, 5.00", "3.15, 2.00, 2.03, 3.16"})
    @DisplayName("rounds to two decimals")
    void rounding(String price, String average, String points, String expected) {
        BigDecimal result = policy.newPrice(new BigDecimal(price), new BigDecimal(average), new BigDecimal(points));
        assertThat(result.scale()).isEqualTo(2);
        assertThat(result).isEqualByComparingTo(expected);
    }
}
