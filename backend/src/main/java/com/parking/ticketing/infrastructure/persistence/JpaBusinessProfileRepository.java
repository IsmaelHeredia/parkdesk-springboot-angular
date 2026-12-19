package com.parking.ticketing.infrastructure.persistence;

import com.parking.ticketing.domain.model.BusinessProfile;
import com.parking.ticketing.domain.repository.BusinessProfileRepository;
import java.time.Clock;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaBusinessProfileRepository implements BusinessProfileRepository {

    private final SpringDataBusinessProfileRepository jpa;
    private final Clock clock;

    public JpaBusinessProfileRepository(SpringDataBusinessProfileRepository jpa, Clock clock) {
        this.jpa = jpa;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public BusinessProfile current() {
        return jpa.findById(BusinessProfileEntity.SINGLETON_ID)
            .map(BusinessProfileEntity::toDomain)
            .orElseGet(BusinessProfile::defaults);
    }

    @Override
    @Transactional
    public BusinessProfile save(BusinessProfile profile) {
        return jpa.saveAndFlush(BusinessProfileEntity.from(profile, clock.instant())).toDomain();
    }
}
