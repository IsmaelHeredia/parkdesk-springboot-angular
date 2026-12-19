package com.parking.parking.application.command;

import com.parking.parking.application.dto.ParkingSessionView;
import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.domain.exception.VehicleAlreadyParkedException;
import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import com.parking.shared.domain.event.DomainEvent;
import java.time.Clock;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckInVehicleUseCase {

    private final ParkingSessionRepository repository;
    private final SessionViewAssembler assembler;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public CheckInVehicleUseCase(ParkingSessionRepository repository, SessionViewAssembler assembler,
                                 ApplicationEventPublisher events, Clock clock) {
        this.repository = repository;
        this.assembler = assembler;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ParkingSessionView execute(CheckInCommand command) {
        LicensePlate plate = command.foreignPlate()
            ? LicensePlate.foreign(command.plate())
            : LicensePlate.of(command.plate());

        if (repository.existsActiveByPlate(plate)) {
            throw new VehicleAlreadyParkedException(plate);
        }

        ParkingSession session = ParkingSession.checkIn(plate, command.vehicleType(), clock.instant());
        List<DomainEvent> pending = session.pullEvents();
        ParkingSession saved = repository.save(session);
        pending.forEach(e -> events.publishEvent((Object) e));
        return assembler.toView(saved);
    }
}
