package com.parking.parking.domain.repository;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionId;
import java.util.List;
import java.util.Optional;

public interface ParkingSessionRepository {

    ParkingSession save(ParkingSession session);

    Optional<ParkingSession> findById(SessionId id);

    Optional<ParkingSession> findActiveByPlate(LicensePlate plate);

    boolean existsActiveByPlate(LicensePlate plate);

    List<ParkingSession> findAllActive();
}
