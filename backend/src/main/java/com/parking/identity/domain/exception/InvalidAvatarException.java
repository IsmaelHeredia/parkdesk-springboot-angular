package com.parking.identity.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidAvatarException extends DomainException {
    public InvalidAvatarException(String message) {
        super(message);
    }
}
