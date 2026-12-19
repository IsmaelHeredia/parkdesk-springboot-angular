package com.parking.identity.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class WeakPasswordException extends DomainException {
    public WeakPasswordException(String message) {
        super(message);
    }
}
