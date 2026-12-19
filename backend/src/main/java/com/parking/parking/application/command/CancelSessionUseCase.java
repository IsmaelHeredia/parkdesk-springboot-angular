package com.parking.parking.application.command;

import com.parking.parking.application.dto.ParkingSessionView;
import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.domain.exception.SessionNotFoundException;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelSessionUseCase {

    private final ParkingSessionRepository repository;
    private final SessionViewAssembler assembler;

    public CancelSessionUseCase(ParkingSessionRepository repository, SessionViewAssembler assembler) {
        this.repository = repository;
        this.assembler = assembler;
    }

    @Transactional
    public ParkingSessionView execute(UUID sessionId) {
        SessionId id = new SessionId(sessionId);
        ParkingSession session = repository.findById(id).orElseThrow(() -> new SessionNotFoundException(id));
        session.cancel();
        return assembler.toView(repository.save(session));
    }
}
