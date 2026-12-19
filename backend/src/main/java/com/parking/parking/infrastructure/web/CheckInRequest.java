package com.parking.parking.infrastructure.web;

import com.parking.parking.domain.model.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CheckInRequest(
    @NotBlank(message = "La patente es obligatoria")
    @Size(max = 20, message = "La patente es demasiado larga")
    String plate,

    @NotNull(message = "El tipo de vehículo es obligatorio")
    VehicleType vehicleType,

    boolean foreignPlate) {}
