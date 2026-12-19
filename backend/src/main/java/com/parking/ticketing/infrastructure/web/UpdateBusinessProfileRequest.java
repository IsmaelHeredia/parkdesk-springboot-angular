package com.parking.ticketing.infrastructure.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateBusinessProfileRequest(
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60, message = "El nombre no puede superar los 60 caracteres")
    String name,

    @Size(max = 120, message = "La dirección no puede superar los 120 caracteres")
    String address,

    @Size(max = 13, message = "El CUIT es demasiado largo")
    String taxId,

    @Size(max = 30, message = "El teléfono no puede superar los 30 caracteres")
    String phone,

    @Size(max = 200, message = "La leyenda no puede superar los 200 caracteres")
    String footerNote,

    @NotNull(message = "El punto de venta es obligatorio")
    @Min(value = 1, message = "El punto de venta mínimo es 1")
    @Max(value = 9999, message = "El punto de venta máximo es 9999")
    Integer pointOfSale) {}
