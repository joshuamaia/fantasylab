package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "clubs")
public class ClubEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String name;
    @Column(name = "short_name")
    String shortName;
    String city;
    @Column(name = "primary_color")
    String primaryColor;
    @Column(name = "secondary_color")
    String secondaryColor;
    @Column(name = "crest_pattern")
    String crestPattern;
}
