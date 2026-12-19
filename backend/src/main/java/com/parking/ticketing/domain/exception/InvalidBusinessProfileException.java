package com.parking.ticketing.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidBusinessProfileException extends DomainException {
    public InvalidBusinessProfileException(String message) {
        super(message);
    }
}
