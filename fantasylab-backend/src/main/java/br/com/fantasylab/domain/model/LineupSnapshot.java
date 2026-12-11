package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Formation;

import java.math.BigDecimal;
import java.util.List;

/** Frozen copy of a confirmed lineup at the moment a round started. Never modified afterwards. */
public record LineupSnapshot(Long id, Long roundId, Long teamId, Formation formation, Long captainId,
                             BigDecimal teamValue, List<SnapshotPlayer> players) {

    public List<Long> playerIds() {
        return players.stream().map(SnapshotPlayer::playerId).toList();
    }
}
