package com.parking.parking.domain.exception;

import com.parking.parking.domain.model.SessionId;
import com.parking.shared.domain.exception.NotFoundException;

public class SessionNotFoundException extends NotFoundException {
    public SessionNotFoundException(SessionId id) {
        super("No existe la sesión " + id.value());
    }
}
