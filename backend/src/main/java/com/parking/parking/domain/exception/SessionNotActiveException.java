package com.parking.parking.domain.exception;

import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.model.SessionStatus;
import com.parking.shared.domain.exception.ConflictException;

public class SessionNotActiveException extends ConflictException {
    public SessionNotActiveException(SessionId id, SessionStatus status) {
        super("La sesión " + id.value() + " no está activa (estado: " + status + ")");
    }
}
