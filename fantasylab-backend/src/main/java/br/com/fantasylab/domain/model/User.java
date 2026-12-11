package br.com.fantasylab.domain.model;

import br.com.fantasylab.domain.enums.Role;

public record User(Long id, String username, String passwordHash, String displayName, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
