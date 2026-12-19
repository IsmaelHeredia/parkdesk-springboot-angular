package com.parking.tariff.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidTariffException extends DomainException {
    public InvalidTariffException(String message) {
        super(message);
    }
}
