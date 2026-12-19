package com.parking.parking.application.dto;

import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ParkingSessionView(
    UUID id,
    String plate,
    VehicleType vehicleType,
    String vehicleTypeLabel,
    Instant entryTime,
    Instant exitTime,
    BigDecimal amount,
    boolean amountEstimated,
    SessionStatus status,
    long stayMinutes,
    String stayText,
    boolean withinTolerance) {}
