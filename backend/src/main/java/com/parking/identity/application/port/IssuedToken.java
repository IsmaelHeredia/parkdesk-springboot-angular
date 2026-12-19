package com.parking.identity.application.port;

import java.time.Instant;

public record IssuedToken(String token, Instant expiresAt) {}
