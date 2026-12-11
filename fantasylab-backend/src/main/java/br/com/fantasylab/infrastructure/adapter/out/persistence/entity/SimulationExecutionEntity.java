package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.SimulationSpeed;
import br.com.fantasylab.domain.enums.SimulationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "simulation_executions")
public class SimulationExecutionEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "round_id")
    Long roundId;
    @Enumerated(EnumType.STRING)
    SimulationStatus status;
    @Enumerated(EnumType.STRING)
    SimulationSpeed speed;
    @Column(name = "current_minute")
    int currentMinute;
    @Column(name = "started_at")
    Instant startedAt;
    @Column(name = "finished_at")
    Instant finishedAt;
    @Column(name = "last_progress_at")
    Instant lastProgressAt;
    @Column(name = "error_message")
    String errorMessage;
    int attempts;
    @Column(name = "started_by")
    String startedBy;
    @Version
    Long version;
}
