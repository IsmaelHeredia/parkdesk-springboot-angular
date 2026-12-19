package com.parking.reporting.infrastructure.persistence;

import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;
import com.parking.reporting.application.dto.SessionReportRow;
import com.parking.reporting.application.port.ReportingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcReportingRepository implements ReportingRepository {

    private static final String STAY_MINUTES = "FLOOR(EXTRACT(EPOCH FROM (exit_time - entry_time)) / 60)";
    private static final String COMPLETED_IN_PERIOD =
        "status = 'COMPLETED' AND exit_time >= :from AND exit_time < :to";
    private static final String ENTRIES_IN_PERIOD =
        "status <> 'CANCELLED' AND entry_time >= :from AND entry_time < :to";

    private record Where(String sql, MapSqlParameterSource params) {}

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcReportingRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<SessionReportRow> findCompleted(SessionFilter filter, int limit, long offset) {
        Where where = where(filter);
        where.params().addValue("limit", limit).addValue("offset", offset);
        String sql = "SELECT id, license_plate, vehicle_type, entry_time, exit_time, amount_charged, "
            + "CAST(" + STAY_MINUTES + " AS bigint) AS stay_minutes "
            + "FROM parking_session WHERE " + where.sql()
            + " ORDER BY exit_time DESC, id LIMIT :limit OFFSET :offset";
        return jdbc.query(sql, where.params(), this::mapRow);
    }

    @Override
    public long countCompleted(SessionFilter filter) {
        Where where = where(filter);
        Long total = jdbc.queryForObject(
            "SELECT COUNT(*) FROM parking_session WHERE " + where.sql(), where.params(), Long.class);
        return total == null ? 0 : total;
    }

    @Override
    public PeriodTotals totals(Instant from, Instant to) {
        String sql = "SELECT COUNT(*) AS sessions, COALESCE(SUM(amount_charged), 0) AS revenue, "
            + "CAST(COALESCE(SUM(" + STAY_MINUTES + "), 0) AS bigint) AS stay_minutes "
            + "FROM parking_session WHERE " + COMPLETED_IN_PERIOD;
        return jdbc.queryForObject(sql, period(from, to), (rs, i) -> new PeriodTotals(
            rs.getLong("sessions"), money(rs.getBigDecimal("revenue")), rs.getLong("stay_minutes")));
    }

    @Override
    public List<TypeAggregate> revenueByType(Instant from, Instant to) {
        String sql = "SELECT vehicle_type, COUNT(*) AS sessions, COALESCE(SUM(amount_charged), 0) AS revenue, "
            + "CAST(COALESCE(SUM(" + STAY_MINUTES + "), 0) AS bigint) AS stay_minutes "
            + "FROM parking_session WHERE " + COMPLETED_IN_PERIOD + " GROUP BY vehicle_type";
        return jdbc.query(sql, period(from, to), (rs, i) -> new TypeAggregate(
            VehicleType.valueOf(rs.getString("vehicle_type")), rs.getLong("sessions"),
            money(rs.getBigDecimal("revenue")), rs.getLong("stay_minutes")));
    }

    @Override
    public List<DailyAggregate> dailyRevenue(Instant from, Instant to, ZoneId zone) {
        String sql = "SELECT CAST(exit_time AT TIME ZONE :zone AS date) AS local_day, "
            + "COUNT(*) AS sessions, COALESCE(SUM(amount_charged), 0) AS revenue "
            + "FROM parking_session WHERE " + COMPLETED_IN_PERIOD + " GROUP BY 1 ORDER BY 1";
        return jdbc.query(sql, period(from, to).addValue("zone", zone.getId()), (rs, i) -> new DailyAggregate(
            rs.getObject("local_day", LocalDate.class), rs.getLong("sessions"),
            money(rs.getBigDecimal("revenue"))));
    }

    @Override
    public long countEntries(Instant from, Instant to) {
        Long total = jdbc.queryForObject(
            "SELECT COUNT(*) FROM parking_session WHERE " + ENTRIES_IN_PERIOD, period(from, to), Long.class);
        return total == null ? 0 : total;
    }

    @Override
    public List<HourAggregate> entriesByHour(Instant from, Instant to, ZoneId zone) {
        String sql = "SELECT CAST(EXTRACT(HOUR FROM entry_time AT TIME ZONE :zone) AS integer) AS entry_hour, "
            + "COUNT(*) AS entry_count FROM parking_session WHERE " + ENTRIES_IN_PERIOD
            + " GROUP BY 1 ORDER BY 1";
        return jdbc.query(sql, period(from, to).addValue("zone", zone.getId()),
            (rs, i) -> new HourAggregate(rs.getInt("entry_hour"), rs.getLong("entry_count")));
    }

    @Override
    public List<ParkedByType> parkedByType() {
        return jdbc.query(
            "SELECT vehicle_type, COUNT(*) AS parked FROM parking_session "
                + "WHERE status = 'ACTIVE' GROUP BY vehicle_type",
            new MapSqlParameterSource(),
            (rs, i) -> new ParkedByType(VehicleType.valueOf(rs.getString("vehicle_type")), rs.getLong("parked")));
    }

    private static Where where(SessionFilter filter) {
        StringBuilder sql = new StringBuilder(COMPLETED_IN_PERIOD);
        MapSqlParameterSource params = period(filter.from(), filter.to());
        if (filter.vehicleType() != null) {
            sql.append(" AND vehicle_type = :type");
            params.addValue("type", filter.vehicleType().name());
        }
        if (filter.plateContains() != null && !filter.plateContains().isBlank()) {
            sql.append(" AND license_plate LIKE :plate");
            params.addValue("plate", "%" + filter.plateContains() + "%");
        }
        return new Where(sql.toString(), params);
    }

    private static MapSqlParameterSource period(Instant from, Instant to) {
        return new MapSqlParameterSource()
            .addValue("from", OffsetDateTime.ofInstant(from, ZoneOffset.UTC))
            .addValue("to", OffsetDateTime.ofInstant(to, ZoneOffset.UTC));
    }

    private SessionReportRow mapRow(ResultSet rs, int rowNum) throws SQLException {
        VehicleType type = VehicleType.valueOf(rs.getString("vehicle_type"));
        long minutes = rs.getLong("stay_minutes");
        return new SessionReportRow(
            rs.getObject("id", UUID.class),
            rs.getString("license_plate"),
            type,
            type.label(),
            rs.getObject("entry_time", OffsetDateTime.class).toInstant(),
            rs.getObject("exit_time", OffsetDateTime.class).toInstant(),
            minutes,
            StayDuration.ofMinutes(minutes).humanReadable(),
            money(rs.getBigDecimal("amount_charged")));
    }

    private static BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
