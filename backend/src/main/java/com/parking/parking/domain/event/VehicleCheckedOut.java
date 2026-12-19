package com.parking.parking.domain.event;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.model.StayDuration;
import com.parking.shared.domain.event.DomainEvent;
import com.parking.shared.domain.model.Money;
import java.time.Instant;

public record VehicleCheckedOut(
    SessionId sessionId, LicensePlate plate, Instant exitTime, StayDuration stay, Money amount)
    implements DomainEvent {

    @Override
    public Instant occurredOn() {
        return exitTime;
    }
}
