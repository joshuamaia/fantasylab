package br.com.fantasylab.infrastructure.adapter.out.persistence.entity;

import br.com.fantasylab.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class UserEntity extends AuditableEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true)
    String username;
    @Column(name = "password_hash", nullable = false)
    String passwordHash;
    @Column(name = "display_name", nullable = false)
    String displayName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Role role;
}
