package com.parking.reporting.application.query;

import com.parking.parking.domain.model.VehicleType;
import com.parking.reporting.application.dto.DailyRevenue;
import com.parking.reporting.application.dto.DashboardView;
import com.parking.reporting.application.dto.RevenueSummary;
import com.parking.reporting.application.dto.SessionReportPage;
import com.parking.reporting.application.dto.SessionReportRow;
import com.parking.reporting.application.dto.TypeBreakdown;
import com.parking.reporting.application.exception.InvalidReportRangeException;
import com.parking.reporting.application.port.ReportingRepository;
import com.parking.reporting.application.port.ReportingRepository.DailyAggregate;
import com.parking.reporting.application.port.ReportingRepository.HourAggregate;
import com.parking.reporting.application.port.ReportingRepository.ParkedByType;
import com.parking.reporting.application.port.ReportingRepository.PeriodTotals;
import com.parking.reporting.application.port.ReportingRepository.SessionFilter;
import com.parking.reporting.application.port.ReportingRepository.TypeAggregate;
import com.parking.shared.domain.model.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportingQueries {

    public static final int DEFAULT_RANGE_DAYS = 30;
    public static final int MAX_RANGE_DAYS = 366;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_DASHBOARD_DAYS = 90;

    private record DateRange(LocalDate from, LocalDate to) {}

    private final ReportingRepository repository;
    private final Clock clock;
    private final ZoneId zone;
    private final int capacity;

    public ReportingQueries(ReportingRepository repository, Clock clock,
                            @Qualifier("businessZone") ZoneId zone,
                            @Value("${app.parking.capacity:50}") int capacity) {
        this.repository = repository;
        this.clock = clock;
        this.zone = zone;
        this.capacity = capacity;
    }

    public SessionReportPage sessions(SessionReportQuery query) {
        DateRange range = resolve(query.from(), query.to());
        int size = Math.min(Math.max(query.size(), 1), MAX_PAGE_SIZE);
        int page = Math.max(query.page(), 0);

        SessionFilter filter = new SessionFilter(startOf(range.from()), startOf(range.to().plusDays(1)),
            query.vehicleType(), normalizePlate(query.plate()));

        long total = repository.countCompleted(filter);
        List<SessionReportRow> items = total == 0
            ? List.of()
            : repository.findCompleted(filter, size, (long) page * size);
        int totalPages = (int) ((total + size - 1) / size);
        return new SessionReportPage(items, page, size, total, totalPages);
    }

    public RevenueSummary summary(LocalDate from, LocalDate to) {
        DateRange range = resolve(from, to);
        Instant start = startOf(range.from());
        Instant end = startOf(range.to().plusDays(1));

        PeriodTotals totals = repository.totals(start, end);
        return new RevenueSummary(range.from(), range.to(), totals.sessions(), totals.revenue(),
            average(totals.totalStayMinutes(), totals.sessions()), totals.totalStayMinutes(),
            breakdown(repository.revenueByType(start, end)),
            dailySeries(range.from(), range.to(), repository.dailyRevenue(start, end, zone)));
    }

    public DashboardView dashboard(int days) {
        int period = Math.min(Math.max(days, 1), MAX_DASHBOARD_DAYS);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate first = today.minusDays(period - 1L);

        Instant todayStart = startOf(today);
        Instant todayEnd = startOf(today.plusDays(1));
        Instant periodStart = startOf(first);

        PeriodTotals todayTotals = repository.totals(todayStart, todayEnd);
        long entriesToday = repository.countEntries(todayStart, todayEnd);
        PeriodTotals periodTotals = repository.totals(periodStart, todayEnd);

        List<DashboardView.HourBucket> hours = hourBuckets(repository.entriesByHour(periodStart, todayEnd, zone));
        Integer peakHour = null;
        long max = 0;
        for (DashboardView.HourBucket bucket : hours) {
            if (bucket.entries() > max) {
                max = bucket.entries();
                peakHour = bucket.hour();
            }
        }

        return new DashboardView(clock.instant(),
            new DashboardView.Today(today, entriesToday, todayTotals.sessions(), todayTotals.revenue()),
            occupancy(repository.parkedByType()),
            period,
            periodTotals.revenue(),
            dailySeries(first, today, repository.dailyRevenue(periodStart, todayEnd, zone)),
            breakdown(repository.revenueByType(periodStart, todayEnd)),
            hours,
            peakHour);
    }

    private DateRange resolve(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock.withZone(zone));
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_RANGE_DAYS - 1L);
        if (start.isAfter(end)) {
            throw new InvalidReportRangeException("La fecha desde no puede ser posterior a la fecha hasta");
        }
        if (ChronoUnit.DAYS.between(start, end) + 1 > MAX_RANGE_DAYS) {
            throw new InvalidReportRangeException("El período no puede superar " + MAX_RANGE_DAYS + " días");
        }
        return new DateRange(start, end);
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay(zone).toInstant();
    }

    private static String normalizePlate(String raw) {
        if (raw == null) {
            return null;
        }
        String n = raw.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        if (n.length() > 10) {
            n = n.substring(0, 10);
        }
        return n.isEmpty() ? null : n;
    }

    private static long average(long totalMinutes, long sessions) {
        return sessions == 0 ? 0 : totalMinutes / sessions;
    }

    private List<TypeBreakdown> breakdown(List<TypeAggregate> aggregates) {
        Map<VehicleType, TypeAggregate> byType = new EnumMap<>(VehicleType.class);
        aggregates.forEach(a -> byType.put(a.vehicleType(), a));
        return Arrays.stream(VehicleType.values()).map(type -> {
            TypeAggregate a = byType.get(type);
            return a == null
                ? new TypeBreakdown(type, type.label(), 0, Money.ZERO.amount(), 0)
                : new TypeBreakdown(type, type.label(), a.sessions(), a.revenue(),
                    average(a.totalStayMinutes(), a.sessions()));
        }).toList();
    }

    private List<DailyRevenue> dailySeries(LocalDate from, LocalDate to, List<DailyAggregate> aggregates) {
        Map<LocalDate, DailyAggregate> byDate = new HashMap<>();
        aggregates.forEach(a -> byDate.put(a.date(), a));
        return from.datesUntil(to.plusDays(1)).map(date -> {
            DailyAggregate a = byDate.get(date);
            return a == null
                ? new DailyRevenue(date, 0, Money.ZERO.amount())
                : new DailyRevenue(date, a.sessions(), a.revenue());
        }).toList();
    }

    private List<DashboardView.HourBucket> hourBuckets(List<HourAggregate> aggregates) {
        long[] counts = new long[24];
        aggregates.stream()
            .filter(a -> a.hour() >= 0 && a.hour() < 24)
            .forEach(a -> counts[a.hour()] = a.entries());
        return java.util.stream.IntStream.range(0, 24)
            .mapToObj(h -> new DashboardView.HourBucket(h, counts[h]))
            .toList();
    }

    private DashboardView.Occupancy occupancy(List<ParkedByType> parked) {
        Map<VehicleType, Long> counts = new EnumMap<>(VehicleType.class);
        parked.forEach(p -> counts.put(p.vehicleType(), p.count()));
        List<DashboardView.ParkedType> byType = Arrays.stream(VehicleType.values())
            .map(t -> new DashboardView.ParkedType(t, t.label(), counts.getOrDefault(t, 0L)))
            .toList();
        long total = byType.stream().mapToLong(DashboardView.ParkedType::count).sum();
        int percent = capacity > 0 ? (int) Math.round(total * 100.0 / capacity) : 0;
        int available = (int) Math.max(0, capacity - total);
        return new DashboardView.Occupancy(total, capacity, available, percent, byType);
    }
}
