package br.com.fantasylab.domain.port.out;

import br.com.fantasylab.domain.model.User;

public interface TokenProviderPort {
    String issue(User user);
    long expirationSeconds();
}
