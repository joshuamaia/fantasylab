package br.com.fantasylab.application.usecase;

import br.com.fantasylab.domain.exception.BusinessException;
import br.com.fantasylab.domain.exception.ErrorCode;
import br.com.fantasylab.domain.exception.NotFoundException;
import br.com.fantasylab.domain.model.FantasyTeam;
import br.com.fantasylab.domain.model.User;
import br.com.fantasylab.domain.port.in.AuthUseCase;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.domain.port.out.FantasyTeamRepositoryPort;
import br.com.fantasylab.domain.port.out.PasswordHasherPort;
import br.com.fantasylab.domain.port.out.TokenProviderPort;
import br.com.fantasylab.domain.port.out.UserRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService implements AuthUseCase {

    private final UserRepositoryPort users;
    private final FantasyTeamRepositoryPort teams;
    private final PasswordHasherPort hasher;
    private final TokenProviderPort tokens;

    public AuthService(UserRepositoryPort users, FantasyTeamRepositoryPort teams, PasswordHasherPort hasher,
                       TokenProviderPort tokens) {
        this.users = users;
        this.teams = teams;
        this.hasher = hasher;
        this.tokens = tokens;
    }

    @Override
    public Views.AuthView login(String username, String password) {
        User user = users.findByUsername(username == null ? "" : username.trim().toLowerCase())
                .filter(u -> hasher.matches(password, u.passwordHash()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Invalid username or password"));
        return new Views.AuthView(tokens.issue(user), "Bearer", tokens.expirationSeconds(), toView(user));
    }

    @Override
    public Views.CurrentUserView currentUser(Long userId) {
        return toView(users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId)));
    }

    private Views.CurrentUserView toView(User user) {
        FantasyTeam team = teams.findByUserId(user.id()).orElse(null);
        return new Views.CurrentUserView(user.id(), user.username(), user.displayName(), user.role(),
                team == null ? null : team.getId(), team == null ? null : team.getName());
    }
}
