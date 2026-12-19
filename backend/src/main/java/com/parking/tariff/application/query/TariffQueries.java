package com.parking.tariff.application.query;

import com.parking.tariff.application.dto.TariffPolicyView;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TariffQueries {

    private final TariffPolicyRepository repository;

    public TariffQueries(TariffPolicyRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public TariffPolicyView current() {
        return TariffPolicyView.from(repository.current());
    }
}
