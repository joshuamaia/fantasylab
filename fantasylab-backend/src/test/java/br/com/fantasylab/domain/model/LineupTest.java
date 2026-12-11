package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Formation;
import br.com.fantasylab.domain.enums.LineupStatus;
import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static br.com.fantasylab.domain.TestData.player;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineupTest {

    static Lineup full433() {
        Lineup lineup = Lineup.empty(1L, Formation.F_4_3_3);
        long id = 1;
        lineup.addPlayer(player(id++, Position.GOALKEEPER, "5"));
        for (int i = 0; i < 2; i++) lineup.addPlayer(player(id++, Position.FULLBACK, "5"));
        for (int i = 0; i < 2; i++) lineup.addPlayer(player(id++, Position.DEFENDER, "5"));
        for (int i = 0; i < 3; i++) lineup.addPlayer(player(id++, Position.MIDFIELDER, "5"));
        for (int i = 0; i < 3; i++) lineup.addPlayer(player(id++, Position.FORWARD, "5"));
        return lineup;
    }

    private static ErrorCode code(Throwable e) {
        return ((BusinessException) e).getCode();
    }

    @Test
    @DisplayName("does not allow the same player twice")
    void duplicatePlayer() {
        Lineup lineup = Lineup.empty(1L, Formation.F_4_3_3);
        lineup.addPlayer(player(10, Position.FORWARD, "5"));
        assertThatThrownBy(() -> lineup.addPlayer(player(10, Position.FORWARD, "5")))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.PLAYER_ALREADY_IN_LINEUP));
    }

    @Test
    @DisplayName("respects the positions required by the formation")
    void positionFull() {
        Lineup lineup = Lineup.empty(1L, Formation.F_3_5_2);
        assertThatThrownBy(() -> lineup.addPlayer(player(1, Position.FULLBACK, "5")))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.POSITION_FULL));
        lineup.addPlayer(player(2, Position.GOALKEEPER, "5"));
        assertThatThrownBy(() -> lineup.addPlayer(player(3, Position.GOALKEEPER, "5")))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.POSITION_FULL));
    }

    @Test
    @DisplayName("only available players can be hired")
    void unavailablePlayer() {
        Lineup lineup = Lineup.empty(1L, Formation.F_4_3_3);
        for (PlayerStatus status : new PlayerStatus[]{PlayerStatus.INJURED, PlayerStatus.SUSPENDED,
                PlayerStatus.DOUBTFUL}) {
            assertThatThrownBy(() -> lineup.addPlayer(player(1, 1, Position.FORWARD, "5", status)))
                    .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.PLAYER_NOT_AVAILABLE));
        }
    }

    @Test
    @DisplayName("an incomplete lineup can be saved as draft but not confirmed")
    void incompleteLineup() {
        Lineup lineup = Lineup.empty(1L, Formation.F_4_3_3);
        lineup.addPlayer(player(1, Position.GOALKEEPER, "5"));
        lineup.saveAsDraft();
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.DRAFT);
        assertThatThrownBy(lineup::confirm)
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.LINEUP_INCOMPLETE));
        assertThat(lineup.isValidForRound()).isFalse();
    }

    @Test
    @DisplayName("confirmation requires a captain inside the lineup")
    void captainRequired() {
        Lineup lineup = full433();
        assertThatThrownBy(lineup::confirm)
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.CAPTAIN_REQUIRED));
        assertThatThrownBy(() -> lineup.chooseCaptain(999L))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.CAPTAIN_NOT_IN_LINEUP));
        lineup.chooseCaptain(11L);
        lineup.confirm();
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.CONFIRMED);
        assertThat(lineup.isValidForRound()).isTrue();
    }

    @Test
    @DisplayName("changing formation keeps players and reports the adjustments needed")
    void changeFormation() {
        Lineup lineup = full433();
        lineup.chooseCaptain(1L);
        lineup.confirm();
        Map<Position, Integer> adjustments = lineup.changeFormation(Formation.F_3_5_2);
        assertThat(lineup.getPlayers()).hasSize(11);
        assertThat(lineup.getStatus()).isEqualTo(LineupStatus.DRAFT);
        // 4-3-3 -> 3-5-2: 2 fullbacks to remove, 1 defender and 2 midfielders missing, 1 forward to remove
        assertThat(adjustments).containsEntry(Position.FULLBACK, 2).containsEntry(Position.DEFENDER, -1)
                .containsEntry(Position.MIDFIELDER, -2).containsEntry(Position.FORWARD, 1);
        assertThatThrownBy(lineup::confirm)
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.LINEUP_POSITIONS_MISMATCH));
    }

    @Test
    @DisplayName("removing the captain clears the captaincy")
    void removeCaptain() {
        Lineup lineup = full433();
        lineup.chooseCaptain(5L);
        lineup.removePlayer(5L);
        assertThat(lineup.getCaptainId()).isNull();
        assertThatThrownBy(() -> lineup.removePlayer(5L))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.PLAYER_NOT_IN_LINEUP));
    }
}
