package com.parking.tariff.application.dto;

import com.parking.parking.domain.model.VehicleType;
import com.parking.tariff.domain.model.TariffPolicy;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

public record TariffPolicyView(int toleranceMinutes, int fractionMinutes, Integer dailyCapHours,
                               List<RateView> rates) {

    public record RateView(VehicleType vehicleType, String label, BigDecimal hourlyRate) {}

    public static TariffPolicyView from(TariffPolicy p) {
        List<RateView> rates = Arrays.stream(VehicleType.values())
            .map(t -> new RateView(t, t.label(), p.rateFor(t).amount()))
            .toList();
        return new TariffPolicyView(p.toleranceMinutes(), p.fractionMinutes(), p.dailyCapHours(), rates);
    }
}
