package com.parking.parking.application.query;

import com.parking.parking.application.dto.ParkingSessionView;
import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.domain.exception.SessionNotFoundException;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParkingQueries {

    private final ParkingSessionRepository repository;
    private final SessionViewAssembler assembler;

    public ParkingQueries(ParkingSessionRepository repository, SessionViewAssembler assembler) {
        this.repository = repository;
        this.assembler = assembler;
    }

    @Transactional(readOnly = true)
    public List<ParkingSessionView> listActive() {
        return repository.findAllActive().stream().map(assembler::toView).toList();
    }

    @Transactional(readOnly = true)
    public ParkingSessionView getById(UUID sessionId) {
        SessionId id = new SessionId(sessionId);
        return repository.findById(id).map(assembler::toView)
            .orElseThrow(() -> new SessionNotFoundException(id));
    }
}
