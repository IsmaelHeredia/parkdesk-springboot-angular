package com.parking.tariff.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTariffPolicyRepository extends JpaRepository<TariffPolicyEntity, Integer> {}
