package com.parking.identity.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class AdminUser {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UserId id;
    private Username username;
    private String passwordHash;
    private boolean mustChangePassword;
    private int failedAttempts;
    private Instant lockedUntil;
    private int tokenVersion;
    private Instant avatarUpdatedAt;
    private final Instant createdAt;

    private AdminUser(UserId id, Username username, String passwordHash, boolean mustChangePassword,
                      int failedAttempts, Instant lockedUntil, int tokenVersion,
                      Instant avatarUpdatedAt, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.mustChangePassword = mustChangePassword;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
        this.tokenVersion = tokenVersion;
        this.avatarUpdatedAt = avatarUpdatedAt;
        this.createdAt = createdAt;
    }

    public static AdminUser create(Username username, String passwordHash, boolean mustChangePassword,
                                   Instant now) {
        Objects.requireNonNull(username);
        Objects.requireNonNull(passwordHash);
        return new AdminUser(UserId.generate(), username, passwordHash, mustChangePassword,
            0, null, 0, null, Objects.requireNonNull(now));
    }

    public static AdminUser restore(UserId id, Username username, String passwordHash,
                                    boolean mustChangePassword, int failedAttempts, Instant lockedUntil,
                                    int tokenVersion, Instant avatarUpdatedAt, Instant createdAt) {
        return new AdminUser(id, username, passwordHash, mustChangePassword, failedAttempts,
            lockedUntil, tokenVersion, avatarUpdatedAt, createdAt);
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public long lockRemainingSeconds(Instant now) {
        return isLocked(now) ? Math.max(1, Duration.between(now, lockedUntil).toSeconds()) : 0;
    }

    public void registerFailedLogin(Instant now) {
        if (lockedUntil != null && !lockedUntil.isAfter(now)) {
            failedAttempts = 0;
            lockedUntil = null;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lockedUntil = now.plus(LOCK_DURATION);
        }
    }

    public void registerSuccessfulLogin() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public void changeUsername(Username newUsername) {
        this.username = Objects.requireNonNull(newUsername);
    }

    public void changePasswordHash(String newHash) {
        this.passwordHash = Objects.requireNonNull(newHash);
        this.mustChangePassword = false;
        this.tokenVersion++;
        registerSuccessfulLogin();
    }

    public void markAvatarUpdated(Instant now) {
        this.avatarUpdatedAt = Objects.requireNonNull(now);
    }

    public void clearAvatar() {
        this.avatarUpdatedAt = null;
    }

    public boolean hasAvatar() { return avatarUpdatedAt != null; }
    public UserId id() { return id; }
    public Username username() { return username; }
    public String passwordHash() { return passwordHash; }
    public boolean mustChangePassword() { return mustChangePassword; }
    public int failedAttempts() { return failedAttempts; }
    public Instant lockedUntil() { return lockedUntil; }
    public int tokenVersion() { return tokenVersion; }
    public Instant avatarUpdatedAt() { return avatarUpdatedAt; }
    public Instant createdAt() { return createdAt; }
}
