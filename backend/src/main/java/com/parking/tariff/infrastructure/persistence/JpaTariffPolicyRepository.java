package com.parking.tariff.infrastructure.persistence;

import com.parking.tariff.domain.model.TariffPolicy;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import java.time.Clock;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaTariffPolicyRepository implements TariffPolicyRepository {

    private final SpringDataTariffPolicyRepository jpa;
    private final Clock clock;

    public JpaTariffPolicyRepository(SpringDataTariffPolicyRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public TariffPolicy current() {
        return jpa.findById(TariffPolicyEntity.SINGLETON_ID)
            .map(TariffPolicyEntity::toDomain)
            .orElseGet(TariffPolicy::defaults);
    }

    @Override
    @Transactional
    public TariffPolicy save(TariffPolicy policy) {
        return jpa.saveAndFlush(TariffPolicyEntity.from(policy, clock.instant())).toDomain();
    }
}
