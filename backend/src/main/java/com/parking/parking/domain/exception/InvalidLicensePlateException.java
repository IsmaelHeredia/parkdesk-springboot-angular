package com.parking.parking.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidLicensePlateException extends DomainException {
    public InvalidLicensePlateException(String message) {
        super(message);
    }
}
