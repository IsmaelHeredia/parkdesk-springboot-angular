package com.parking.identity.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.parking.identity.application.dto.LoginResult;
import com.parking.identity.application.port.IssuedToken;
import com.parking.identity.application.port.PasswordHasher;
import com.parking.identity.application.port.TokenIssuer;
import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.Username;
import com.parking.identity.domain.repository.AdminUserRepository;
import com.parking.shared.domain.exception.TooManyAttemptsException;
import com.parking.shared.domain.exception.UnauthorizedException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-11-24T15:00:00Z");

    @Mock AdminUserRepository users;
    @Mock PasswordHasher hasher;
    @Mock TokenIssuer tokens;

    private LoginUseCase useCase;
    private AdminUser admin;

    @BeforeEach
    void setUp() {
        when(hasher.hash(anyString())).thenReturn("dummy-hash");
        useCase = new LoginUseCase(users, hasher, tokens, Clock.fixed(NOW, ZoneOffset.UTC));
        admin = AdminUser.create(Username.of("admin"), "hash", false, NOW);
    }

    @Test
    @DisplayName("credenciales correctas: devuelve token y reinicia los intentos")
    void ok() {
        admin.registerFailedLogin(NOW);
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(hasher.matches("Clave-123456", "hash")).thenReturn(true);
        when(users.save(any(AdminUser.class))).thenAnswer(inv -> inv.getArgument(0));
        when(tokens.issue(admin)).thenReturn(new IssuedToken("jwt", NOW.plusSeconds(3600)));

        LoginResult result = useCase.execute(new LoginCommand("  ADMIN ", "Clave-123456"));

        assertThat(result.token()).isEqualTo("jwt");
        assertThat(result.profile().username()).isEqualTo("admin");
        assertThat(admin.failedAttempts()).isZero();
    }

    @Test
    @DisplayName("usuario inexistente: 401, compara contra el hash descartable y no guarda nada")
    void usuarioInexistente() {
        when(users.findByUsername("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(new LoginCommand("nadie", "x")))
            .isInstanceOf(UnauthorizedException.class);

        verify(hasher).matches("x", "dummy-hash");
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("contraseña incorrecta: 401 y registra el intento fallido")
    void passwordIncorrecta() {
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(users.save(any(AdminUser.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> useCase.execute(new LoginCommand("admin", "mala")))
            .isInstanceOf(UnauthorizedException.class);

        assertThat(admin.failedAttempts()).isEqualTo(1);
        verify(users).save(admin);
    }

    @Test
    @DisplayName("cuenta bloqueada: 429 sin siquiera comparar la contraseña")
    void bloqueada() {
        for (int i = 0; i < AdminUser.MAX_FAILED_ATTEMPTS; i++) {
            admin.registerFailedLogin(NOW);
        }
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> useCase.execute(new LoginCommand("admin", "Clave-123456")))
            .isInstanceOf(TooManyAttemptsException.class);

        verify(hasher, never()).matches(anyString(), anyString());
    }
}
