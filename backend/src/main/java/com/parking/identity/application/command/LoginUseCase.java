package com.parking.identity.application.command;

import com.parking.identity.application.dto.LoginResult;
import com.parking.identity.application.dto.ProfileView;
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
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUseCase {

    private final AdminUserRepository users;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final Clock clock;
    private final String dummyHash;

    public LoginUseCase(AdminUserRepository users, PasswordHasher hasher, TokenIssuer tokens, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.tokens = tokens;
        this.clock = clock;
        this.dummyHash = hasher.hash("contraseña-descartable-para-igualar-tiempos");
    }

    @Transactional(noRollbackFor = {UnauthorizedException.class, TooManyAttemptsException.class})
    public LoginResult execute(LoginCommand command) {
        Instant now = clock.instant();
        String password = command.password() == null ? "" : command.password();

        Optional<AdminUser> found = users.findByUsername(Username.normalize(command.username()));
        if (found.isEmpty()) {
            hasher.matches(password, dummyHash);
            throw invalidCredentials();
        }

        AdminUser user = found.get();
        if (user.isLocked(now)) {
            throw new TooManyAttemptsException(user.lockRemainingSeconds(now));
        }
        if (!hasher.matches(password, user.passwordHash())) {
            user.registerFailedLogin(now);
            users.save(user);
            if (user.isLocked(now)) {
                throw new TooManyAttemptsException(user.lockRemainingSeconds(now));
            }
            throw invalidCredentials();
        }

        user.registerSuccessfulLogin();
        AdminUser saved = users.save(user);
        IssuedToken token = tokens.issue(saved);
        return new LoginResult(token.token(), token.expiresAt(), ProfileView.from(saved));
    }

    private static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("Usuario o contraseña incorrectos");
    }
}
