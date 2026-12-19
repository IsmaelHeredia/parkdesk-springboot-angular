package com.parking.parking.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidExitTimeException extends DomainException {
    public InvalidExitTimeException(String message) {
        super(message);
    }
}
