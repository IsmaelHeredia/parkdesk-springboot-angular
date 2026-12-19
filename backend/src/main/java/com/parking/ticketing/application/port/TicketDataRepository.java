package com.parking.ticketing.application.port;

import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TicketDataRepository {

    record TicketData(long ticketNumber, String plate, VehicleType vehicleType, Instant entryTime,
                      Instant exitTime, BigDecimal amount, SessionStatus status) {}

    Optional<TicketData> find(UUID sessionId);
}
