package com.parking.identity.domain.model;

import com.parking.identity.domain.exception.WeakPasswordException;
import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {}

    public static void validate(String raw) {
        if (raw == null || raw.length() < MIN_LENGTH) {
            throw new WeakPasswordException("La contraseña debe tener al menos " + MIN_LENGTH + " caracteres");
        }
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new WeakPasswordException("La contraseña es demasiado larga (máximo " + MAX_BYTES + " bytes)");
        }
        if (raw.chars().noneMatch(Character::isLetter) || raw.chars().noneMatch(Character::isDigit)) {
            throw new WeakPasswordException("La contraseña debe incluir al menos una letra y un número");
        }
    }
}
