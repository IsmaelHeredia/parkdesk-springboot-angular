package com.parking.reporting.application.port;

import com.parking.parking.domain.model.VehicleType;
import com.parking.reporting.application.dto.SessionReportRow;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public interface ReportingRepository {

    record SessionFilter(Instant from, Instant to, VehicleType vehicleType, String plateContains) {}

    record PeriodTotals(long sessions, BigDecimal revenue, long totalStayMinutes) {}

    record TypeAggregate(VehicleType vehicleType, long sessions, BigDecimal revenue, long totalStayMinutes) {}

    record DailyAggregate(LocalDate date, long sessions, BigDecimal revenue) {}

    record HourAggregate(int hour, long entries) {}

    record ParkedByType(VehicleType vehicleType, long count) {}

    List<SessionReportRow> findCompleted(SessionFilter filter, int limit, long offset);

    long countCompleted(SessionFilter filter);

    PeriodTotals totals(Instant from, Instant to);

    List<TypeAggregate> revenueByType(Instant from, Instant to);

    List<DailyAggregate> dailyRevenue(Instant from, Instant to, ZoneId zone);

    long countEntries(Instant from, Instant to);

    List<HourAggregate> entriesByHour(Instant from, Instant to, ZoneId zone);

    List<ParkedByType> parkedByType();
}
