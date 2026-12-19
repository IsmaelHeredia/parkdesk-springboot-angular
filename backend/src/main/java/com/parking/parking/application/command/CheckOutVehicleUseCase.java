package com.parking.parking.application.command;

import com.parking.parking.application.dto.ParkingSessionView;
import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.application.port.FeeQuote;
import com.parking.parking.application.port.FeeQuoter;
import com.parking.parking.domain.exception.SessionNotActiveException;
import com.parking.parking.domain.exception.SessionNotFoundException;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import com.parking.shared.domain.event.DomainEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckOutVehicleUseCase {

    private final ParkingSessionRepository repository;
    private final FeeQuoter feeQuoter;
    private final SessionViewAssembler assembler;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public CheckOutVehicleUseCase(ParkingSessionRepository repository, FeeQuoter feeQuoter,
                                  SessionViewAssembler assembler, ApplicationEventPublisher events,
                                  Clock clock) {
        this.repository = repository;
        this.feeQuoter = feeQuoter;
        this.assembler = assembler;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ParkingSessionView execute(UUID sessionId) {
        SessionId id = new SessionId(sessionId);
        ParkingSession session = repository.findById(id).orElseThrow(() -> new SessionNotFoundException(id));
        if (!session.isActive()) {
            throw new SessionNotActiveException(id, session.status());
        }

        Instant now = clock.instant();
        FeeQuote quote = feeQuoter.quote(session.vehicleType(), session.stayDuration(now));
        session.checkOut(now, quote.amount());

        List<DomainEvent> pending = session.pullEvents();
        ParkingSession saved = repository.save(session);
        pending.forEach(e -> events.publishEvent((Object) e));
        return assembler.toView(saved);
    }
}
