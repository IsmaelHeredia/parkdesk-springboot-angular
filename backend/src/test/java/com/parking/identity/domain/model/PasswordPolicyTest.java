package com.parking.identity.domain.model;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.identity.domain.exception.WeakPasswordException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordPolicyTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"corta1", "sinnumeros", "12345678"})
    @DisplayName("rechaza contraseñas cortas o sin letra y número")
    void rechaza(String raw) {
        assertThatThrownBy(() -> PasswordPolicy.validate(raw)).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    @DisplayName("rechaza más de 72 bytes (límite de BCrypt)")
    void demasiadoLarga() {
        String raw = "a1" + "x".repeat(71);
        assertThatThrownBy(() -> PasswordPolicy.validate(raw)).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    @DisplayName("acepta una contraseña razonable")
    void acepta() {
        assertThatCode(() -> PasswordPolicy.validate("Clave-segura-9")).doesNotThrowAnyException();
    }
}
