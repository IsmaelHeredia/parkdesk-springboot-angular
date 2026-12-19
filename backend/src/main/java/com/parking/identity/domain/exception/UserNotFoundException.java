package com.parking.identity.domain.exception;

import com.parking.shared.domain.exception.NotFoundException;

public class UserNotFoundException extends NotFoundException {
    public UserNotFoundException() {
        super("No existe el usuario");
    }
}
