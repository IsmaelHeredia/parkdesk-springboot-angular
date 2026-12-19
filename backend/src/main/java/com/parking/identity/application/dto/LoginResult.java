package com.parking.identity.application.dto;

import java.time.Instant;

public record LoginResult(String token, Instant expiresAt, ProfileView profile) {}
