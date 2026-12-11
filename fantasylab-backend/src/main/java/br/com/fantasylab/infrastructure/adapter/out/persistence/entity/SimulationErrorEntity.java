package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "simulation_errors")
public class SimulationErrorEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "execution_id")
    Long executionId;
    @Column(name = "round_id")
    Long roundId;
    String message;
    @Column(name = "occurred_at")
    Instant occurredAt;
}
