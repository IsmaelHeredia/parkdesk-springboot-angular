package com.parking.tariff.infrastructure.acl;

import com.parking.parking.application.port.FeeQuote;
import com.parking.parking.application.port.FeeQuoter;
import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;
import com.parking.tariff.domain.model.FeeResult;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import com.parking.tariff.domain.service.FeeCalculator;
import org.springframework.stereotype.Component;

@Component
public class TariffFeeQuoter implements FeeQuoter {

    private final TariffPolicyRepository policies;
    private final FeeCalculator calculator;

    public TariffFeeQuoter(TariffPolicyRepository policies, FeeCalculator calculator) {
        this.policies = policies;
        this.calculator = calculator;
    }

    @Override
    public FeeQuote quote(VehicleType type, StayDuration stay) {
        FeeResult result = calculator.calculate(policies.current(), type, stay);
        return new FeeQuote(result.amount(), result.withinTolerance(), result.hourlyRate());
    }
}
