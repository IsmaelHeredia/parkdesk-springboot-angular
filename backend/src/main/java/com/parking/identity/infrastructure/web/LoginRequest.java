package com.parking.identity.infrastructure.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "El usuario es obligatorio")
    @Size(max = 50, message = "El usuario es demasiado largo")
    String username,

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(max = 128, message = "La contraseña es demasiado larga")
    String password) {}
