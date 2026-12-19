package com.parking.identity.application.command;

import com.parking.identity.application.dto.LoginResult;
import com.parking.identity.application.dto.ProfileView;
import com.parking.identity.application.port.IssuedToken;
import com.parking.identity.application.port.PasswordHasher;
import com.parking.identity.application.port.TokenIssuer;
import com.parking.identity.domain.exception.InvalidCurrentPasswordException;
import com.parking.identity.domain.exception.UserNotFoundException;
import com.parking.identity.domain.exception.WeakPasswordException;
import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.Avatar;
import com.parking.identity.domain.model.PasswordPolicy;
import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.model.Username;
import com.parking.identity.domain.repository.AdminUserRepository;
import com.parking.identity.domain.repository.AvatarRepository;
import com.parking.shared.domain.exception.TooManyAttemptsException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(noRollbackFor = {InvalidCurrentPasswordException.class, TooManyAttemptsException.class})
public class ProfileCommands {

    private final AdminUserRepository users;
    private final AvatarRepository avatars;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final Clock clock;

    public ProfileCommands(AdminUserRepository users, AvatarRepository avatars, PasswordHasher hasher,
                           TokenIssuer tokens, Clock clock) {
        this.users = users;
        this.avatars = avatars;
        this.hasher = hasher;
        this.tokens = tokens;
        this.clock = clock;
    }

    public ProfileView changeUsername(UUID userId, String currentPassword, String newUsername) {
        AdminUser user = load(userId);
        verifyCurrentPassword(user, currentPassword);
        user.changeUsername(Username.of(newUsername));
        return ProfileView.from(users.save(user));
    }

    public LoginResult changePassword(UUID userId, String currentPassword, String newPassword) {
        AdminUser user = load(userId);
        verifyCurrentPassword(user, currentPassword);
        PasswordPolicy.validate(newPassword);
        if (newPassword.equals(currentPassword)) {
            throw new WeakPasswordException("La nueva contraseña debe ser distinta de la actual");
        }
        user.changePasswordHash(hasher.hash(newPassword));
        AdminUser saved = users.save(user);
        IssuedToken token = tokens.issue(saved);
        return new LoginResult(token.token(), token.expiresAt(), ProfileView.from(saved));
    }

    public ProfileView setAvatar(UUID userId, byte[] imageBytes) {
        AdminUser user = load(userId);
        Avatar avatar = Avatar.fromBytes(imageBytes);
        avatars.save(user.id(), avatar);
        user.markAvatarUpdated(clock.instant());
        return ProfileView.from(users.save(user));
    }

    public ProfileView removeAvatar(UUID userId) {
        AdminUser user = load(userId);
        avatars.delete(user.id());
        user.clearAvatar();
        return ProfileView.from(users.save(user));
    }

    private AdminUser load(UUID userId) {
        return users.findById(new UserId(userId)).orElseThrow(UserNotFoundException::new);
    }

    private void verifyCurrentPassword(AdminUser user, String raw) {
        Instant now = clock.instant();
        if (user.isLocked(now)) {
            throw new TooManyAttemptsException(user.lockRemainingSeconds(now));
        }
        if (raw == null || !hasher.matches(raw, user.passwordHash())) {
            user.registerFailedLogin(now);
            users.save(user);
            throw new InvalidCurrentPasswordException();
        }
    }
}
