package com.parking.ticketing.infrastructure.persistence;

import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.VehicleType;
import com.parking.ticketing.application.port.TicketDataRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcTicketDataRepository implements TicketDataRepository {

    private static final String SQL = """
        SELECT ticket_number, license_plate, vehicle_type, entry_time, exit_time, amount_charged, status
        FROM parking_session WHERE id = :id""";

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcTicketDataRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<TicketData> find(UUID sessionId) {
        return jdbc.query(SQL, new MapSqlParameterSource("id", sessionId), (rs, i) -> {
            OffsetDateTime exit = rs.getObject("exit_time", OffsetDateTime.class);
            BigDecimal amount = rs.getBigDecimal("amount_charged");
            return new TicketData(
                rs.getLong("ticket_number"),
                rs.getString("license_plate"),
                VehicleType.valueOf(rs.getString("vehicle_type")),
                rs.getObject("entry_time", OffsetDateTime.class).toInstant(),
                exit == null ? null : exit.toInstant(),
                amount,
                SessionStatus.valueOf(rs.getString("status")));
        }).stream().findFirst();
    }
}
