package com.parking.ticketing.application.command;

import com.parking.ticketing.application.dto.BusinessProfileView;
import com.parking.ticketing.domain.model.BusinessProfile;
import com.parking.ticketing.domain.repository.BusinessProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessProfileCommands {

    private final BusinessProfileRepository repository;

    public BusinessProfileCommands(BusinessProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public BusinessProfileView update(UpdateBusinessProfileCommand c) {
        BusinessProfile profile = new BusinessProfile(
            c.name(), c.address(), c.taxId(), c.phone(), c.footerNote(), c.pointOfSale());
        return BusinessProfileView.from(repository.save(profile));
    }
}
