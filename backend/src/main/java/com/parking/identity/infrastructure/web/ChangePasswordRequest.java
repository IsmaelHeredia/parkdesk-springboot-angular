package com.parking.identity.infrastructure.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @NotBlank(message = "La contraseña actual es obligatoria")
    @Size(max = 128, message = "La contraseña es demasiado larga")
    String currentPassword,

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(max = 128, message = "La contraseña es demasiado larga")
    String newPassword) {}
