package br.com.fantasylab.infrastructure.security;

import br.com.fantasylab.domain.enums.Role;

/** Principal stored in the security context for authenticated requests. */
public record AuthenticatedUser(Long id, String username, Role role) {
}
