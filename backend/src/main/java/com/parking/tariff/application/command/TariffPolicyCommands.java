package com.parking.tariff.application.command;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.application.dto.TariffPolicyView;
import com.parking.tariff.domain.model.TariffPolicy;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TariffPolicyCommands {

    private final TariffPolicyRepository repository;

    public TariffPolicyCommands(TariffPolicyRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TariffPolicyView update(UpdateTariffCommand command) {
        Map<VehicleType, Money> rates = new EnumMap<>(VehicleType.class);
        command.hourlyRates().forEach((type, amount) -> rates.put(type, Money.of(amount)));

        TariffPolicy policy = new TariffPolicy(
            command.toleranceMinutes(), command.fractionMinutes(), command.dailyCapHours(), rates);
        return TariffPolicyView.from(repository.save(policy));
    }

    @Transactional
    public TariffPolicyView reset() {
        return TariffPolicyView.from(repository.save(TariffPolicy.defaults()));
    }
}
