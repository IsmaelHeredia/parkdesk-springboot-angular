package com.parking.identity.infrastructure.security;

import java.util.UUID;

public record AuthenticatedUser(UUID id, String username) {}
