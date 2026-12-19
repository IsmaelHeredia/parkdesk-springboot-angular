package com.parking.identity.domain.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidCurrentPasswordException extends DomainException {
    public InvalidCurrentPasswordException() {
        super("La contraseña actual es incorrecta");
    }
}
