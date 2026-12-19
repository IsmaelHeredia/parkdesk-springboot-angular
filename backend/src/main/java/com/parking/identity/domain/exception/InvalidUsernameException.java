package com.parking.identity.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidUsernameException extends DomainException {
    public InvalidUsernameException(String message) {
        super(message);
    }
}
