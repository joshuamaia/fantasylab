package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.Position;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "lineup_snapshot_players")
public class LineupSnapshotPlayerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "snapshot_id")
    LineupSnapshotEntity snapshot;
    @Column(name = "player_id")
    Long playerId;
    @Column(name = "player_name")
    String playerName;
    @Column(name = "club_id")
    Long clubId;
    @Enumerated(EnumType.STRING)
    Position position;
    BigDecimal price;
}
