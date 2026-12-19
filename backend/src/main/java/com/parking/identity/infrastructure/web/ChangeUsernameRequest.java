package com.parking.identity.infrastructure.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeUsernameRequest(
    @NotBlank(message = "La contraseña actual es obligatoria")
    @Size(max = 128, message = "La contraseña es demasiado larga")
    String currentPassword,

    @NotBlank(message = "El nuevo usuario es obligatorio")
    @Size(max = 50, message = "El usuario es demasiado largo")
    String newUsername) {}
