package com.parking.parking.infrastructure.persistence;

import com.parking.parking.domain.model.SessionStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataParkingSessionRepository extends JpaRepository<ParkingSessionEntity, UUID> {

    Optional<ParkingSessionEntity> findByLicensePlateAndStatus(String licensePlate, SessionStatus status);

    boolean existsByLicensePlateAndStatus(String licensePlate, SessionStatus status);

    List<ParkingSessionEntity> findByStatusOrderByEntryTimeAsc(SessionStatus status);
}
