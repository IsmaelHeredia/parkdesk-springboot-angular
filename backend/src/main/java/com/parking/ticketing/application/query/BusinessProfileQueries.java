package com.parking.ticketing.application.query;

import com.parking.ticketing.application.dto.BusinessProfileView;
import com.parking.ticketing.domain.repository.BusinessProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessProfileQueries {

    private final BusinessProfileRepository repository;

    public BusinessProfileQueries(BusinessProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public BusinessProfileView current() {
        return BusinessProfileView.from(repository.current());
    }
}
