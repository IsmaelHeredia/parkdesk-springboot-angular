package com.parking.ticketing.domain.repository;

import com.parking.ticketing.domain.model.BusinessProfile;

public interface BusinessProfileRepository {

    BusinessProfile current();

    BusinessProfile save(BusinessProfile profile);
}
