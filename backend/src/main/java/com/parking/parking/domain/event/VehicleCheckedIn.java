package com.parking.parking.domain.event;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.event.DomainEvent;
import java.time.Instant;

public record VehicleCheckedIn(
    SessionId sessionId, LicensePlate plate, VehicleType vehicleType, Instant entryTime)
    implements DomainEvent {

    @Override
    public Instant occurredOn() {
        return entryTime;
    }
}
