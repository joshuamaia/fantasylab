package br.com.fantasylab.domain.service;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerScore;

import java.util.SplittableRandom;

/**
 * Updates player availability after a round: red cards suspend for one round, injuries
 * heal over time and a few players get injured or become doubtful. Deterministic given the rng.
 */
public class PlayerStatusPolicy {

    public void update(Player player, PlayerScore roundScore, SplittableRandom rng) {
        double roll = rng.nextDouble();
        int duration = 1 + rng.nextInt(3);
        boolean played = roundScore != null && roundScore.played();
        if (roundScore != null && roundScore.redCards() > 0) {
            player.changeStatus(PlayerStatus.SUSPENDED, 1);
            return;
        }
        switch (player.getStatus()) {
            case SUSPENDED, INJURED -> {
                int remaining = player.getStatusRounds() - 1;
                if (remaining > 0) {
                    player.changeStatus(player.getStatus(), remaining);
                } else if (player.getStatus() == PlayerStatus.INJURED && roll < 0.4) {
                    player.changeStatus(PlayerStatus.DOUBTFUL, 0);
                } else {
                    player.changeStatus(PlayerStatus.AVAILABLE, 0);
                }
            }
            case DOUBTFUL -> {
                if (roll < 0.6) {
                    player.changeStatus(PlayerStatus.AVAILABLE, 0);
                } else if (roll < 0.7) {
                    player.changeStatus(PlayerStatus.INJURED, duration);
                }
            }
            case AVAILABLE -> {
                if (played && roll < 0.02) {
                    player.changeStatus(PlayerStatus.INJURED, duration);
                } else if (played && roll < 0.045) {
                    player.changeStatus(PlayerStatus.DOUBTFUL, 0);
                }
            }
        }
    }
}
