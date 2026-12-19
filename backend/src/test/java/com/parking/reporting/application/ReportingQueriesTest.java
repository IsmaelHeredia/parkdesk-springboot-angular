package com.parking.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.parking.parking.domain.model.VehicleType;
import com.parking.reporting.application.dto.DashboardView;
import com.parking.reporting.application.dto.RevenueSummary;
import com.parking.reporting.application.dto.SessionReportPage;
import com.parking.reporting.application.dto.SessionReportRow;
import com.parking.reporting.application.exception.InvalidReportRangeException;
import com.parking.reporting.application.port.ReportingRepository;
import com.parking.reporting.application.port.ReportingRepository.DailyAggregate;
import com.parking.reporting.application.port.ReportingRepository.HourAggregate;
import com.parking.reporting.application.port.ReportingRepository.ParkedByType;
import com.parking.reporting.application.port.ReportingRepository.PeriodTotals;
import com.parking.reporting.application.port.ReportingRepository.SessionFilter;
import com.parking.reporting.application.port.ReportingRepository.TypeAggregate;
import com.parking.reporting.application.query.ReportingQueries;
import com.parking.reporting.application.query.SessionReportQuery;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportingQueriesTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final Instant NOW = Instant.parse("2026-11-24T15:00:00Z");

    @Mock ReportingRepository repository;

    private ReportingQueries queries;

    @BeforeEach
    void setUp() {
        queries = new ReportingQueries(repository, Clock.fixed(NOW, ZoneOffset.UTC), ZONE, 50);
    }

    private static Instant utc(String s) {
        return Instant.parse(s);
    }

    @Test
    @DisplayName("resumen: calcula el promedio, completa los días vacíos y los tipos sin movimiento")
    void resumen() {
        Instant start = utc("2026-11-22T03:00:00Z");
        Instant end = utc("2026-11-25T03:00:00Z");
        when(repository.totals(start, end)).thenReturn(new PeriodTotals(3, new BigDecimal("11500.00"), 255));
        when(repository.revenueByType(start, end)).thenReturn(List.of(
            new TypeAggregate(VehicleType.CAR, 2, new BigDecimal("10000.00"), 210),
            new TypeAggregate(VehicleType.MOTORCYCLE, 1, new BigDecimal("1500.00"), 45)));
        when(repository.dailyRevenue(start, end, ZONE)).thenReturn(List.of(
            new DailyAggregate(LocalDate.of(2026, 11, 24), 3, new BigDecimal("11500.00"))));

        RevenueSummary s = queries.summary(LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 24));

        assertThat(s.sessions()).isEqualTo(3);
        assertThat(s.totalRevenue()).isEqualByComparingTo("11500");
        assertThat(s.totalStayMinutes()).isEqualTo(255);
        assertThat(s.averageStayMinutes()).isEqualTo(85);

        assertThat(s.daily()).hasSize(3);
        assertThat(s.daily().get(0).date()).isEqualTo(LocalDate.of(2026, 11, 22));
        assertThat(s.daily().get(0).sessions()).isZero();
        assertThat(s.daily().get(0).revenue()).isEqualByComparingTo("0");
        assertThat(s.daily().get(2).revenue()).isEqualByComparingTo("11500");

        assertThat(s.byVehicleType()).hasSize(5);
        assertThat(s.byVehicleType().get(1).vehicleType()).isEqualTo(VehicleType.CAR);
        assertThat(s.byVehicleType().get(1).averageStayMinutes()).isEqualTo(105);
        assertThat(s.byVehicleType().get(4).vehicleType()).isEqualTo(VehicleType.TRUCK);
        assertThat(s.byVehicleType().get(4).sessions()).isZero();
        assertThat(s.byVehicleType().get(4).averageStayMinutes()).isZero();
    }

    @Test
    @DisplayName("sin fechas usa los últimos 30 días terminando hoy (hora argentina)")
    void rangoPorDefecto() {
        when(repository.totals(utc("2026-10-26T03:00:00Z"), utc("2026-11-25T03:00:00Z")))
            .thenReturn(new PeriodTotals(0, BigDecimal.ZERO, 0));

        RevenueSummary s = queries.summary(null, null);

        assertThat(s.from()).isEqualTo(LocalDate.of(2026, 10, 26));
        assertThat(s.to()).isEqualTo(LocalDate.of(2026, 11, 24));
        assertThat(s.daily()).hasSize(30);
        assertThat(s.averageStayMinutes()).isZero();
    }

    @Test
    @DisplayName("rechaza rangos invertidos o de más de 366 días")
    void rangosInvalidos() {
        assertThatThrownBy(() -> queries.summary(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 23)))
            .isInstanceOf(InvalidReportRangeException.class);
        assertThatThrownBy(() -> queries.summary(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 11, 24)))
            .isInstanceOf(InvalidReportRangeException.class);
    }

    @Test
    @DisplayName("listado: normaliza la patente, limita el tamaño de página y calcula el desplazamiento")
    void listado() {
        SessionFilter filter = new SessionFilter(
            utc("2026-11-24T03:00:00Z"), utc("2026-11-25T03:00:00Z"), null, "AB12");
        SessionReportRow row = new SessionReportRow(UUID.randomUUID(), "AB123CD", VehicleType.CAR, "Auto",
            NOW, NOW, 0, "0 min", BigDecimal.ZERO);
        when(repository.countCompleted(filter)).thenReturn(250L);
        when(repository.findCompleted(filter, 100, 200L)).thenReturn(List.of(row));

        LocalDate today = LocalDate.of(2026, 11, 24);
        SessionReportPage page = queries.sessions(new SessionReportQuery(today, today, null, " ab-12 ", 2, 1000));

        assertThat(page.size()).isEqualTo(100);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.totalItems()).isEqualTo(250);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.items()).containsExactly(row);
    }

    @Test
    @DisplayName("listado sin resultados no consulta las filas")
    void listadoVacio() {
        when(repository.countCompleted(any(SessionFilter.class))).thenReturn(0L);

        SessionReportPage page = queries.sessions(new SessionReportQuery(null, null, null, "###", -3, 0));

        assertThat(page.items()).isEmpty();
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(1);
        assertThat(page.totalPages()).isZero();
    }

    @Test
    @DisplayName("dashboard: KPIs de hoy, ocupación, horas pico y series")
    void dashboard() {
        Instant todayStart = utc("2026-11-24T03:00:00Z");
        Instant todayEnd = utc("2026-11-25T03:00:00Z");
        Instant periodStart = utc("2026-11-22T03:00:00Z");
        when(repository.totals(todayStart, todayEnd)).thenReturn(new PeriodTotals(2, new BigDecimal("6500.00"), 165));
        when(repository.countEntries(todayStart, todayEnd)).thenReturn(3L);
        when(repository.totals(periodStart, todayEnd)).thenReturn(new PeriodTotals(5, new BigDecimal("20000.00"), 400));
        when(repository.entriesByHour(periodStart, todayEnd, ZONE))
            .thenReturn(List.of(new HourAggregate(8, 2), new HourAggregate(17, 5)));
        when(repository.parkedByType()).thenReturn(List.of(
            new ParkedByType(VehicleType.CAR, 10), new ParkedByType(VehicleType.MOTORCYCLE, 5)));

        DashboardView d = queries.dashboard(3);

        assertThat(d.days()).isEqualTo(3);
        assertThat(d.generatedAt()).isEqualTo(NOW);
        assertThat(d.today().date()).isEqualTo(LocalDate.of(2026, 11, 24));
        assertThat(d.today().entries()).isEqualTo(3);
        assertThat(d.today().exits()).isEqualTo(2);
        assertThat(d.today().revenue()).isEqualByComparingTo("6500");
        assertThat(d.periodRevenue()).isEqualByComparingTo("20000");

        assertThat(d.occupancy().parked()).isEqualTo(15);
        assertThat(d.occupancy().capacity()).isEqualTo(50);
        assertThat(d.occupancy().available()).isEqualTo(35);
        assertThat(d.occupancy().percent()).isEqualTo(30);
        assertThat(d.occupancy().byType()).hasSize(5);

        assertThat(d.peakHours()).hasSize(24);
        assertThat(d.peakHours().get(17).entries()).isEqualTo(5);
        assertThat(d.peakHours().get(0).entries()).isZero();
        assertThat(d.peakHour()).isEqualTo(17);

        assertThat(d.dailyRevenue()).hasSize(3);
        assertThat(d.revenueByType()).hasSize(5);
    }

    @Test
    @DisplayName("dashboard: sin ingresos no hay hora pico, y los días se limitan a 1..90")
    void dashboardLimites() {
        lenient().when(repository.totals(any(Instant.class), any(Instant.class)))
            .thenReturn(new PeriodTotals(0, BigDecimal.ZERO, 0));

        DashboardView grande = queries.dashboard(1000);
        assertThat(grande.days()).isEqualTo(90);
        assertThat(grande.dailyRevenue()).hasSize(90);
        assertThat(grande.peakHour()).isNull();

        assertThat(queries.dashboard(0).days()).isEqualTo(1);
        verify(repository, times(2)).parkedByType();
    }
}
