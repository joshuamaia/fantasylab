package br.com.fantasylab.infrastructure.adapter.in.rest;

import br.com.fantasylab.application.dto.Requests;
import br.com.fantasylab.domain.port.in.Views;
import br.com.fantasylab.infrastructure.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import br.com.fantasylab.domain.port.in.AuthUseCase;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "JWT authentication")
public class AuthController {

    private final AuthUseCase auth;

    public AuthController(AuthUseCase auth) {
        this.auth = auth;
    }

    @Operation(summary = "Authenticates with username and password and returns a JWT")
    @PostMapping("/login")
    public Views.AuthView login(@Valid @RequestBody Requests.LoginRequest request) {
        return auth.login(request.username(), request.password());
    }

    @Operation(summary = "Current authenticated user")
    @GetMapping("/me")
    public Views.CurrentUserView me(@AuthenticationPrincipal AuthenticatedUser user) {
        return auth.currentUser(user.id());
    }
}
