package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.service.PatrimonyCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FantasyTeamTest {

    @Test
    @DisplayName("starts with FC$ 100.00")
    void initialBudget() {
        assertThat(FantasyTeam.create(1L, "Team").getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("does not allow exceeding the available budget")
    void insufficientBalance() {
        FantasyTeam team = FantasyTeam.create(1L, "Team");
        team.debit(new BigDecimal("95.00"));
        assertThatThrownBy(() -> team.debit(new BigDecimal("5.01")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE));
        assertThat(team.getBalance()).isEqualByComparingTo("5.00");
        team.debit(new BigDecimal("5.00"));
        assertThat(team.getBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("selling refunds the current price")
    void credit() {
        FantasyTeam team = FantasyTeam.create(1L, "Team");
        team.debit(new BigDecimal("10.00"));
        team.credit(new BigDecimal("11.40"));
        assertThat(team.getBalance()).isEqualByComparingTo("101.40");
    }

    @Test
    @DisplayName("patrimony = balance + current value of hired players")
    void patrimony() {
        PatrimonyCalculator calculator = new PatrimonyCalculator();
        assertThat(calculator.patrimony(new BigDecimal("12.50"),
                List.of(new BigDecimal("10.00"), new BigDecimal("7.25")))).isEqualByComparingTo("29.75");
    }

    @Test
    @DisplayName("price changes are reflected once, through the current price")
    void patrimonyAfterValuation() {
        PatrimonyCalculator calculator = new PatrimonyCalculator();
        FantasyTeam team = FantasyTeam.create(1L, "Team");
        team.debit(new BigDecimal("10.00"));
        BigDecimal before = calculator.patrimony(team.getBalance(), List.of(new BigDecimal("10.00")));
        BigDecimal after = calculator.patrimony(team.getBalance(), List.of(new BigDecimal("11.40")));
        assertThat(before).isEqualByComparingTo("100.00");
        assertThat(after).isEqualByComparingTo("101.40");
    }

    @Test
    @DisplayName("registers round points into the total")
    void roundPoints() {
        FantasyTeam team = FantasyTeam.create(1L, "Team");
        team.registerRoundPoints(new BigDecimal("50.5"));
        team.registerRoundPoints(new BigDecimal("-3.25"));
        assertThat(team.getTotalPoints()).isEqualByComparingTo("47.25");
        assertThat(team.getLastRoundPoints()).isEqualByComparingTo("-3.25");
    }
}
