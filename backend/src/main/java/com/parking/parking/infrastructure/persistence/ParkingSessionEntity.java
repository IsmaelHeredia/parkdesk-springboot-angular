package com.parking.parking.infrastructure.persistence;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "parking_session")
public class ParkingSessionEntity {

    @Id
    private UUID id;

    @Column(name = "license_plate", nullable = false, length = 10)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    @Column(name = "entry_time", nullable = false)
    private Instant entryTime;

    @Column(name = "exit_time")
    private Instant exitTime;

    @Column(name = "amount_charged", precision = 12, scale = 2)
    private BigDecimal amountCharged;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    @Version
    private Long version;

    protected ParkingSessionEntity() {
    }

    static ParkingSessionEntity from(ParkingSession session) {
        ParkingSessionEntity entity = new ParkingSessionEntity();
        entity.apply(session);
        return entity;
    }

    void apply(ParkingSession s) {
        this.id = s.id().value();
        this.licensePlate = s.plate().value();
        this.vehicleType = s.vehicleType();
        this.entryTime = s.entryTime();
        this.exitTime = s.exitTime();
        this.amountCharged = s.amountCharged() == null ? null : s.amountCharged().amount();
        this.status = s.status();
    }

    ParkingSession toDomain() {
        return ParkingSession.restore(
            new SessionId(id), new LicensePlate(licensePlate), vehicleType, entryTime, exitTime,
            amountCharged == null ? null : Money.of(amountCharged), status);
    }
}
