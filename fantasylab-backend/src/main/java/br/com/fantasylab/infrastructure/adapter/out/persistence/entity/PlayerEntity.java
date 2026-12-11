package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
@Table(name = "players")
public class PlayerEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "club_id", nullable = false)
    Long clubId;
    String name;
    @Enumerated(EnumType.STRING)
    Position position;
    int age;
    @Column(name = "shirt_number")
    int shirtNumber;
    BigDecimal price;
    @Column(name = "previous_price")
    BigDecimal previousPrice;
    @Column(name = "average_score")
    BigDecimal averageScore;
    @Column(name = "last_score")
    BigDecimal lastScore;
    @Column(name = "total_score")
    BigDecimal totalScore;
    @Column(name = "games_played")
    int gamesPlayed;
    @Enumerated(EnumType.STRING)
    PlayerStatus status;
    @Column(name = "status_rounds")
    int statusRounds;
    @Column(name = "avatar_seed")
    int avatarSeed;
    @Version
    Long version;
    @OneToOne(mappedBy = "player", cascade = CascadeType.ALL, fetch = FetchType.EAGER, optional = false)
    PlayerAttributesEntity attributes;
}
