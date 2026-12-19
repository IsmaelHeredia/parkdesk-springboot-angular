package com.parking.identity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AdminUserTest {

    private static final Instant T0 = Instant.parse("2026-11-24T15:00:00Z");

    private final AdminUser user = AdminUser.create(Username.of("admin"), "hash", true, T0);

    @Test
    @DisplayName("se bloquea al 5.º intento fallido")
    void bloqueo() {
        for (int i = 0; i < 4; i++) {
            user.registerFailedLogin(T0);
            assertThat(user.isLocked(T0)).isFalse();
        }
        user.registerFailedLogin(T0);

        assertThat(user.isLocked(T0.plusSeconds(60))).isTrue();
        assertThat(user.lockRemainingSeconds(T0)).isEqualTo(AdminUser.LOCK_DURATION.toSeconds());
        assertThat(user.isLocked(T0.plus(AdminUser.LOCK_DURATION).plusSeconds(1))).isFalse();
    }

    @Test
    @DisplayName("un ingreso correcto reinicia el contador")
    void ingresoCorrecto() {
        user.registerFailedLogin(T0);
        user.registerFailedLogin(T0);
        user.registerSuccessfulLogin();

        assertThat(user.failedAttempts()).isZero();
        assertThat(user.lockedUntil()).isNull();
    }

    @Test
    @DisplayName("al vencer el bloqueo, un nuevo fallo cuenta como el primero")
    void bloqueoVencido() {
        for (int i = 0; i < 5; i++) {
            user.registerFailedLogin(T0);
        }
        Instant later = T0.plus(Duration.ofMinutes(16));

        user.registerFailedLogin(later);

        assertThat(user.failedAttempts()).isEqualTo(1);
        assertThat(user.isLocked(later)).isFalse();
    }

    @Test
    @DisplayName("cambiar la contraseña sube la versión del token y quita la obligación de cambiarla")
    void cambioDePassword() {
        user.registerFailedLogin(T0);

        user.changePasswordHash("nuevo-hash");

        assertThat(user.passwordHash()).isEqualTo("nuevo-hash");
        assertThat(user.tokenVersion()).isEqualTo(1);
        assertThat(user.mustChangePassword()).isFalse();
        assertThat(user.failedAttempts()).isZero();
    }

    @Test
    @DisplayName("marca y limpia el avatar")
    void avatar() {
        assertThat(user.hasAvatar()).isFalse();
        user.markAvatarUpdated(T0);
        assertThat(user.hasAvatar()).isTrue();
        user.clearAvatar();
        assertThat(user.hasAvatar()).isFalse();
    }
}
