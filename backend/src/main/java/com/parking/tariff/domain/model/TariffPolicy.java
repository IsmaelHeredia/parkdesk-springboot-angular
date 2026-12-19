package com.parking.tariff.domain.model;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.domain.exception.InvalidTariffException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record TariffPolicy(
    int toleranceMinutes,
    int fractionMinutes,
    Integer dailyCapHours,
    Map<VehicleType, Money> hourlyRates) {

    public static final int MAX_TOLERANCE_MINUTES = 120;

    public TariffPolicy {
        if (toleranceMinutes < 0 || toleranceMinutes > MAX_TOLERANCE_MINUTES) {
            throw new InvalidTariffException(
                "La tolerancia debe estar entre 0 y " + MAX_TOLERANCE_MINUTES + " minutos");
        }
        if (fractionMinutes <= 0 || 60 % fractionMinutes != 0) {
            throw new InvalidTariffException(
                "La fracción debe dividir 60 (5, 10, 15, 20, 30 o 60 minutos): " + fractionMinutes);
        }
        if (dailyCapHours != null && (dailyCapHours < 1 || dailyCapHours > 24)) {
            throw new InvalidTariffException("El tope diario debe estar entre 1 y 24 horas");
        }
        Objects.requireNonNull(hourlyRates, "Las tarifas son obligatorias");
        EnumMap<VehicleType, Money> copy = new EnumMap<>(VehicleType.class);
        for (VehicleType type : VehicleType.values()) {
            Money rate = hourlyRates.get(type);
            if (rate == null || rate.isZero()) {
                throw new InvalidTariffException("Falta una tarifa mayor a cero para " + type.label());
            }
            copy.put(type, rate);
        }
        hourlyRates = java.util.Collections.unmodifiableMap(copy);
    }

    public static TariffPolicy defaults() {
        return new TariffPolicy(10, 30, 8, Map.of(
            VehicleType.MOTORCYCLE, Money.ars(1500),
            VehicleType.CAR, Money.ars(2500),
            VehicleType.PICKUP, Money.ars(3000),
            VehicleType.VAN, Money.ars(3500),
            VehicleType.TRUCK, Money.ars(5000)));
    }

    public Money rateFor(VehicleType type) {
        return hourlyRates.get(Objects.requireNonNull(type, "El tipo de vehículo es obligatorio"));
    }

    public boolean hasDailyCap() {
        return dailyCapHours != null;
    }

    public Money maxChargePerDay(VehicleType type) {
        return rateFor(type).times(hasDailyCap() ? dailyCapHours : 24);
    }

    public TariffPolicy withTolerance(int minutes) {
        return new TariffPolicy(minutes, fractionMinutes, dailyCapHours, hourlyRates);
    }

    public TariffPolicy withFraction(int minutes) {
        return new TariffPolicy(toleranceMinutes, minutes, dailyCapHours, hourlyRates);
    }

    public TariffPolicy withDailyCapHours(Integer hours) {
        return new TariffPolicy(toleranceMinutes, fractionMinutes, hours, hourlyRates);
    }

    public TariffPolicy withRate(VehicleType type, Money rate) {
        Map<VehicleType, Money> updated = new EnumMap<>(VehicleType.class);
        updated.putAll(hourlyRates);
        updated.put(type, rate);
        return new TariffPolicy(toleranceMinutes, fractionMinutes, dailyCapHours, updated);
    }
}
