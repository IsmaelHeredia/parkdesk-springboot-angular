package com.parking.tariff.domain.repository;

import com.parking.tariff.domain.model.TariffPolicy;

public interface TariffPolicyRepository {

    TariffPolicy current();

    TariffPolicy save(TariffPolicy policy);
}
