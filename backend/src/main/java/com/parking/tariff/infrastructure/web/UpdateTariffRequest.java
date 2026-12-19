package com.parking.tariff.infrastructure.web;

import com.parking.parking.domain.model.VehicleType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.Map;

public record UpdateTariffRequest(
    @NotNull(message = "La tolerancia es obligatoria")
    @Min(value = 0, message = "La tolerancia no puede ser negativa")
    @Max(value = 120, message = "La tolerancia máxima es de 120 minutos")
    Integer toleranceMinutes,

    @NotNull(message = "La fracción es obligatoria")
    @Min(value = 1, message = "La fracción mínima es de 1 minuto")
    @Max(value = 60, message = "La fracción máxima es de 60 minutos")
    Integer fractionMinutes,

    @Min(value = 1, message = "El tope diario mínimo es de 1 hora")
    @Max(value = 24, message = "El tope diario máximo es de 24 horas")
    Integer dailyCapHours,

    @NotNull(message = "Las tarifas son obligatorias")
    Map<VehicleType,
        @NotNull(message = "La tarifa es obligatoria")
        @Positive(message = "La tarifa debe ser mayor a cero")
        @Digits(integer = 9, fraction = 2, message = "La tarifa admite hasta 2 decimales")
        BigDecimal> hourlyRates) {}
