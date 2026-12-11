package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.TestData;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerStatusPolicyTest {

    private final PlayerStatusPolicy policy = new PlayerStatusPolicy();

    @Test
    @DisplayName("a red card suspends the player for the next round, then he returns")
    void redCardSuspension() {
        Player player = TestData.player(1, Position.FORWARD, "5");
        PlayerScore red = new PlayerScore(1L, 1L, 1L, 1L, Money.of("-3"), 30, 0, 0, 0, 0, 1);
        policy.update(player, red, SeededRandom.of(1));
        assertThat(player.getStatus()).isEqualTo(PlayerStatus.SUSPENDED);
        policy.update(player, null, SeededRandom.of(2));
        assertThat(player.getStatus()).isEqualTo(PlayerStatus.AVAILABLE);
    }

    @Test
    @DisplayName("valuation updates price, previous price and average")
    void applyPerformance() {
        Player player = TestData.player(1, Position.FORWARD, "10.00");
        player.applyRoundPerformance(new BigDecimal("12"), new BigDecimal("11.40"));
        assertThat(player.getPreviousPrice()).isEqualByComparingTo("10.00");
        assertThat(player.getPrice()).isEqualByComparingTo("11.40");
        assertThat(player.priceVariation()).isEqualByComparingTo("1.40");
        assertThat(player.getAverageScore()).isEqualByComparingTo("12.00");
        player.applyRoundPerformance(new BigDecimal("4"), new BigDecimal("10.00"));
        assertThat(player.getAverageScore()).isEqualByComparingTo("8.00");
        assertThat(player.getGamesPlayed()).isEqualTo(2);
    }

    @Test
    @DisplayName("players that did not play keep their price (stable indicator)")
    void absence() {
        Player player = TestData.player(1, Position.FORWARD, "10.00");
        player.applyRoundPerformance(new BigDecimal("12"), new BigDecimal("11.40"));
        player.applyRoundAbsence();
        assertThat(player.getPrice()).isEqualByComparingTo("11.40");
        assertThat(player.priceVariation()).isEqualByComparingTo("0");
    }
}
