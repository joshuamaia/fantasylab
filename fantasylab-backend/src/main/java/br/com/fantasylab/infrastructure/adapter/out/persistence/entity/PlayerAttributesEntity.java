package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "player_attributes")
public class PlayerAttributesEntity {
    @Id
    Long playerId;
    @MapsId
    @OneToOne
    @JoinColumn(name = "player_id")
    PlayerEntity player;
    short attack;
    short defense;
    short creativity;
    short discipline;
    short finishing;
    short goalkeeping;
    short involvement;
}
