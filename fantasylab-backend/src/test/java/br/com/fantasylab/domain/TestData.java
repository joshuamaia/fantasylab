package br.com.fantasylab.domain;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Builders for domain tests. */
public final class TestData {

    private TestData() {
    }

    public static Player player(long id, Position position, String price) {
        return player(id, 1L, position, price, PlayerStatus.AVAILABLE);
    }

    public static Player player(long id, long clubId, Position position, String price, PlayerStatus status) {
        return new Player(id, clubId, "Player " + id, position, 25, (int) (id % 99) + 1, new BigDecimal(price),
                new BigDecimal(price), Money.ZERO, Money.ZERO, Money.ZERO, 0, status, 0, (int) id,
                new PlayerAttributes(60, 60, 60, 70, 60, position == Position.GOALKEEPER ? 75 : 10, 60), null);
    }

    /** A complete 20-player squad for a club (2 GK, 3 FB, 4 CB, 6 MID, 5 FW). */
    public static List<Player> squad(long clubId, long firstId) {
        List<Player> players = new ArrayList<>();
        Position[] template = {Position.GOALKEEPER, Position.GOALKEEPER, Position.FULLBACK, Position.FULLBACK,
                Position.FULLBACK, Position.DEFENDER, Position.DEFENDER, Position.DEFENDER, Position.DEFENDER,
                Position.MIDFIELDER, Position.MIDFIELDER, Position.MIDFIELDER, Position.MIDFIELDER,
                Position.MIDFIELDER, Position.MIDFIELDER, Position.FORWARD, Position.FORWARD, Position.FORWARD,
                Position.FORWARD, Position.FORWARD};
        for (int i = 0; i < template.length; i++) {
            Position p = template[i];
            long id = firstId + i;
            int q = 55 + (int) (id * 7 % 25);
            PlayerAttributes attributes = switch (p) {
                case GOALKEEPER -> new PlayerAttributes(20, q, 30, 70, 15, q + 5, 50);
                case FULLBACK -> new PlayerAttributes(q - 5, q, q - 5, 65, q - 20, 10, q);
                case DEFENDER -> new PlayerAttributes(q - 20, q + 5, q - 20, 60, q - 25, 10, q - 5);
                case MIDFIELDER -> new PlayerAttributes(q, q - 10, q + 5, 70, q - 10, 10, q);
                case FORWARD -> new PlayerAttributes(q + 5, q - 30, q - 5, 65, q + 5, 10, q);
            };
            players.add(new Player(id, clubId, "P" + id, p, 25, i + 1, new BigDecimal("5.00"),
                    new BigDecimal("5.00"), Money.ZERO, Money.ZERO, Money.ZERO, 0, PlayerStatus.AVAILABLE, 0,
                    (int) id, attributes, null));
        }
        return players;
    }
}
