package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.MatchStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "matches")
public class MatchEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "round_id")
    Long roundId;
    @Column(name = "home_club_id")
    Long homeClubId;
    @Column(name = "away_club_id")
    Long awayClubId;
    @Column(name = "home_score")
    int homeScore;
    @Column(name = "away_score")
    int awayScore;
    @Enumerated(EnumType.STRING)
    MatchStatus status;
    @Column(name = "current_minute")
    int currentMinute;
    @Version
    Long version;
}
