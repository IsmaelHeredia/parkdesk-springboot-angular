package com.parking.tariff.infrastructure.persistence;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.domain.model.TariffPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "tariff_policy")
public class TariffPolicyEntity {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "tolerance_minutes", nullable = false)
    private int toleranceMinutes;

    @Column(name = "fraction_minutes", nullable = false)
    private int fractionMinutes;

    @Column(name = "daily_cap_hours")
    private Integer dailyCapHours;

    @Column(name = "rate_motorcycle", nullable = false, precision = 12, scale = 2)
    private BigDecimal rateMotorcycle;

    @Column(name = "rate_car", nullable = false, precision = 12, scale = 2)
    private BigDecimal rateCar;

    @Column(name = "rate_pickup", nullable = false, precision = 12, scale = 2)
    private BigDecimal ratePickup;

    @Column(name = "rate_van", nullable = false, precision = 12, scale = 2)
    private BigDecimal rateVan;

    @Column(name = "rate_truck", nullable = false, precision = 12, scale = 2)
    private BigDecimal rateTruck;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TariffPolicyEntity() {
    }

    static TariffPolicyEntity from(TariffPolicy policy, Instant now) {
        TariffPolicyEntity e = new TariffPolicyEntity();
        e.id = SINGLETON_ID;
        e.toleranceMinutes = policy.toleranceMinutes();
        e.fractionMinutes = policy.fractionMinutes();
        e.dailyCapHours = policy.dailyCapHours();
        e.rateMotorcycle = policy.rateFor(VehicleType.MOTORCYCLE).amount();
        e.rateCar = policy.rateFor(VehicleType.CAR).amount();
        e.ratePickup = policy.rateFor(VehicleType.PICKUP).amount();
        e.rateVan = policy.rateFor(VehicleType.VAN).amount();
        e.rateTruck = policy.rateFor(VehicleType.TRUCK).amount();
        e.updatedAt = now;
        return e;
    }

    TariffPolicy toDomain() {
        return new TariffPolicy(toleranceMinutes, fractionMinutes, dailyCapHours, Map.of(
            VehicleType.MOTORCYCLE, Money.of(rateMotorcycle),
            VehicleType.CAR, Money.of(rateCar),
            VehicleType.PICKUP, Money.of(ratePickup),
            VehicleType.VAN, Money.of(rateVan),
            VehicleType.TRUCK, Money.of(rateTruck)));
    }
}
