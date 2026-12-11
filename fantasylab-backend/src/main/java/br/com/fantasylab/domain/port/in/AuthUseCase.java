package br.com.fantasylab.domain.port.in;

public interface AuthUseCase {
    Views.AuthView login(String username, String password);
    Views.CurrentUserView currentUser(Long userId);
}
