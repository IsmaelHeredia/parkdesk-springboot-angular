package com.parking.reporting.application.exception;

import com.parking.shared.domain.exception.DomainException;

public class InvalidReportRangeException extends DomainException {
    public InvalidReportRangeException(String message) {
        super(message);
    }
}
