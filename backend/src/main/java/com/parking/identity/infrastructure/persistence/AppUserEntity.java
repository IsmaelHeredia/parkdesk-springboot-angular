package com.parking.identity.infrastructure.persistence;

import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.model.Username;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_user")
public class AppUserEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 30)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    @Column(name = "avatar_updated_at")
    private Instant avatarUpdatedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected AppUserEntity() {
    }

    static AppUserEntity from(AdminUser user) {
        AppUserEntity e = new AppUserEntity();
        e.apply(user);
        return e;
    }

    void apply(AdminUser u) {
        this.id = u.id().value();
        this.username = u.username().value();
        this.passwordHash = u.passwordHash();
        this.mustChangePassword = u.mustChangePassword();
        this.failedAttempts = u.failedAttempts();
        this.lockedUntil = u.lockedUntil();
        this.tokenVersion = u.tokenVersion();
        this.avatarUpdatedAt = u.avatarUpdatedAt();
        this.createdAt = u.createdAt();
    }

    AdminUser toDomain() {
        return AdminUser.restore(new UserId(id), Username.of(username), passwordHash, mustChangePassword,
            failedAttempts, lockedUntil, tokenVersion, avatarUpdatedAt, createdAt);
    }
}
