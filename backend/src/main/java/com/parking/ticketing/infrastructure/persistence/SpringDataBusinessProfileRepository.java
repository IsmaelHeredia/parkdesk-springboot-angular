package com.parking.ticketing.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataBusinessProfileRepository extends JpaRepository<BusinessProfileEntity, Integer> {}
