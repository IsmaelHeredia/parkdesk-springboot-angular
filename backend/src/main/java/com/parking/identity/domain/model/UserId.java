package com.parking.identity.domain.model;

import java.util.Objects;
import java.util.UUID;

public record UserId(UUID value) {

    public UserId {
        Objects.requireNonNull(value, "El id de usuario no puede ser nulo");
    }

    public static UserId generate() {
        return new UserId(UUID.randomUUID());
    }
}
