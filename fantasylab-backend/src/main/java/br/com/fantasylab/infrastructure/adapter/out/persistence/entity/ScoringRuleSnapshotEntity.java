package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.EventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "scoring_rule_snapshots")
public class ScoringRuleSnapshotEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "round_id")
    Long roundId;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    EventType eventType;
    BigDecimal points;
    @Column(name = "created_at")
    Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
