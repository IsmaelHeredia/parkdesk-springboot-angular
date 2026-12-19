package com.parking.parking.domain.model;

import java.util.Objects;
import java.util.UUID;

public record SessionId(UUID value) {

    public SessionId {
        Objects.requireNonNull(value, "El id de sesión no puede ser nulo");
    }

    public static SessionId generate() {
        return new SessionId(UUID.randomUUID());
    }

    public static SessionId of(String value) {
        return new SessionId(UUID.fromString(value));
    }
}
