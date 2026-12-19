package com.parking.parking.domain.model;

import com.parking.parking.domain.event.VehicleCheckedIn;
import com.parking.parking.domain.event.VehicleCheckedOut;
import com.parking.parking.domain.exception.SessionNotActiveException;
import com.parking.shared.domain.model.AggregateRoot;
import com.parking.shared.domain.model.Money;
import java.time.Instant;
import java.util.Objects;

public final class ParkingSession extends AggregateRoot {

    private final SessionId id;
    private final LicensePlate plate;
    private final VehicleType vehicleType;
    private final Instant entryTime;
    private Instant exitTime;
    private Money amountCharged;
    private SessionStatus status;

    private ParkingSession(SessionId id, LicensePlate plate, VehicleType vehicleType,
                           Instant entryTime, Instant exitTime, Money amountCharged,
                           SessionStatus status) {
        this.id = id;
        this.plate = plate;
        this.vehicleType = vehicleType;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.amountCharged = amountCharged;
        this.status = status;
    }

    public static ParkingSession checkIn(LicensePlate plate, VehicleType vehicleType, Instant entryTime) {
        Objects.requireNonNull(plate, "La patente es obligatoria");
        Objects.requireNonNull(vehicleType, "El tipo de vehículo es obligatorio");
        Objects.requireNonNull(entryTime, "La hora de entrada es obligatoria");

        ParkingSession session = new ParkingSession(
            SessionId.generate(), plate, vehicleType, entryTime, null, null, SessionStatus.ACTIVE);
        session.registerEvent(new VehicleCheckedIn(session.id, plate, vehicleType, entryTime));
        return session;
    }

    public static ParkingSession restore(SessionId id, LicensePlate plate, VehicleType vehicleType,
                                         Instant entryTime, Instant exitTime, Money amountCharged,
                                         SessionStatus status) {
        return new ParkingSession(id, plate, vehicleType, entryTime, exitTime, amountCharged, status);
    }

    public StayDuration checkOut(Instant exitTime, Money amount) {
        Objects.requireNonNull(exitTime, "La hora de salida es obligatoria");
        Objects.requireNonNull(amount, "El monto es obligatorio");
        ensureActive();

        StayDuration stay = StayDuration.between(entryTime, exitTime);

        this.exitTime = exitTime;
        this.amountCharged = amount;
        this.status = SessionStatus.COMPLETED;
        registerEvent(new VehicleCheckedOut(id, plate, exitTime, stay, amount));
        return stay;
    }

    public void cancel() {
        ensureActive();
        this.status = SessionStatus.CANCELLED;
    }

    public StayDuration stayDuration(Instant now) {
        Instant end = exitTime != null ? exitTime : Objects.requireNonNull(now, "now es obligatorio");
        return StayDuration.between(entryTime, end);
    }

    public boolean isActive() {
        return status == SessionStatus.ACTIVE;
    }

    private void ensureActive() {
        if (status != SessionStatus.ACTIVE) {
            throw new SessionNotActiveException(id, status);
        }
    }

    public SessionId id() { return id; }
    public LicensePlate plate() { return plate; }
    public VehicleType vehicleType() { return vehicleType; }
    public Instant entryTime() { return entryTime; }
    public Instant exitTime() { return exitTime; }
    public Money amountCharged() { return amountCharged; }
    public SessionStatus status() { return status; }
}
