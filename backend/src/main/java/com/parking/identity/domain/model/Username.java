package com.parking.identity.domain.model;

import com.parking.identity.domain.exception.InvalidUsernameException;
import java.util.Locale;
import java.util.regex.Pattern;

public record Username(String value) {

    private static final Pattern VALID = Pattern.compile("[a-z0-9._-]{3,30}");

    public Username {
        value = normalize(value);
        if (!VALID.matcher(value).matches()) {
            throw new InvalidUsernameException(
                "El usuario debe tener de 3 a 30 caracteres: letras, números, punto, guion o guion bajo");
        }
    }

    public static Username of(String raw) {
        return new Username(raw);
    }

    public static String normalize(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return value;
    }
}
