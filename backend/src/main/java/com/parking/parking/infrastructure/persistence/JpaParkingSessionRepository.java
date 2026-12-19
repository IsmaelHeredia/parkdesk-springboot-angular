package com.parking.parking.infrastructure.persistence;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionId;
import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaParkingSessionRepository implements ParkingSessionRepository {

    private final SpringDataParkingSessionRepository jpa;

    public JpaParkingSessionRepository(SpringDataParkingSessionRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public ParkingSession save(ParkingSession session) {
        ParkingSessionEntity entity = jpa.findById(session.id().value())
            .map(existing -> {
                existing.apply(session);
                return existing;
            })
            .orElseGet(() -> ParkingSessionEntity.from(session));
        return jpa.saveAndFlush(entity).toDomain();
    }

    @Override
    public Optional<ParkingSession> findById(SessionId id) {
        return jpa.findById(id.value()).map(ParkingSessionEntity::toDomain);
    }

    @Override
    public Optional<ParkingSession> findActiveByPlate(LicensePlate plate) {
        return jpa.findByLicensePlateAndStatus(plate.value(), SessionStatus.ACTIVE)
            .map(ParkingSessionEntity::toDomain);
    }

    @Override
    public boolean existsActiveByPlate(LicensePlate plate) {
        return jpa.existsByLicensePlateAndStatus(plate.value(), SessionStatus.ACTIVE);
    }

    @Override
    public List<ParkingSession> findAllActive() {
        return jpa.findByStatusOrderByEntryTimeAsc(SessionStatus.ACTIVE).stream()
            .map(ParkingSessionEntity::toDomain)
            .toList();
    }
}
