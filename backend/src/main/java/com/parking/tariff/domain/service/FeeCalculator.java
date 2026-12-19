package com.parking.tariff.domain.service;

import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.domain.model.FeeResult;
import com.parking.tariff.domain.model.TariffPolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

public class FeeCalculator {

    private static final Duration DAY = Duration.ofHours(24);

    public FeeResult calculate(TariffPolicy policy, VehicleType type, StayDuration stay) {
        Money rate = policy.rateFor(type);
        Duration total = stay.value();

        if (total.compareTo(Duration.ofMinutes(policy.toleranceMinutes())) <= 0) {
            return new FeeResult(Money.ZERO, true, rate);
        }

        Money maxPerDay = policy.maxChargePerDay(type);
        long fullDays = total.dividedBy(DAY);
        Duration rest = total.minus(DAY.multipliedBy(fullDays));

        Money restCharge = chargeForFractions(rate, fractionsIn(rest, policy.fractionMinutes()),
            policy.fractionMinutes());
        if (restCharge.compareTo(maxPerDay) > 0) {
            restCharge = maxPerDay;
        }

        Money amount = maxPerDay.times(fullDays).plus(restCharge);
        return new FeeResult(amount, false, rate);
    }

    private long fractionsIn(Duration time, int fractionMinutes) {
        long seconds = time.toSeconds() + (time.getNano() > 0 ? 1 : 0);
        long fractionSeconds = fractionMinutes * 60L;
        return (seconds + fractionSeconds - 1) / fractionSeconds;
    }

    private Money chargeForFractions(Money hourlyRate, long fractions, int fractionMinutes) {
        BigDecimal minutes = BigDecimal.valueOf(fractions * fractionMinutes);
        return Money.of(hourlyRate.amount()
            .multiply(minutes)
            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP));
    }
}
