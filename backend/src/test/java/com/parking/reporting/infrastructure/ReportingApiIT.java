package com.parking.reporting.infrastructure;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.parking.support.AbstractPostgresIT;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class ReportingApiIT extends AbstractPostgresIT {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final RequestPostProcessor ADMIN = user("admin");

    private LocalDate today;
    private LocalDate yesterday;

    private static ZonedDateTime at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(ZONE);
    }

    private void insert(String plate, String type, ZonedDateTime entry, ZonedDateTime exit,
                        String amount, String status) {
        jdbc.update("""
            INSERT INTO parking_session (id, license_plate, vehicle_type, entry_time, exit_time, amount_charged, status)
            VALUES (?, ?, ?, ?, CAST(? AS timestamptz), CAST(? AS numeric), ?)""",
            UUID.randomUUID(), plate, type, entry.toOffsetDateTime(),
            exit == null ? null : exit.toOffsetDateTime(),
            amount == null ? null : new BigDecimal(amount), status);
    }

    @BeforeEach
    void seedSessions() {
        today = LocalDate.now(ZONE);
        yesterday = today.minusDays(1);
        insert("AB123CD", "CAR", at(yesterday, 22, 0), at(yesterday, 23, 30), "5000.00", "COMPLETED");
        insert("AC123CD", "MOTORCYCLE", at(today, 8, 0), at(today, 8, 45), "1500.00", "COMPLETED");
        insert("AD123CD", "CAR", at(today, 9, 10), at(today, 11, 10), "5000.00", "COMPLETED");
        insert("AE123CD", "PICKUP", at(today, 10, 0), null, null, "ACTIVE");
        insert("AF123CD", "CAR", at(today, 10, 30), null, null, "CANCELLED");
        LocalDate old = today.minusDays(40);
        insert("AG123CD", "TRUCK", at(old, 10, 0), at(old, 11, 0), "6000.00", "COMPLETED");
    }

    private ResultActions getAs(String url) throws Exception {
        return mockMvc.perform(get(url).with(ADMIN));
    }

    @Test
    @DisplayName("sin autenticación: 401")
    void sinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/reports/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/reports/sessions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("resumen: totales, promedio, desglose por tipo y serie diaria")
    void resumen() throws Exception {
        getAs("/api/reports/summary?from=" + yesterday + "&to=" + today)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.from").value(yesterday.toString()))
            .andExpect(jsonPath("$.to").value(today.toString()))
            .andExpect(jsonPath("$.sessions").value(3))
            .andExpect(jsonPath("$.totalRevenue").value(11500.0))
            .andExpect(jsonPath("$.totalStayMinutes").value(255))
            .andExpect(jsonPath("$.averageStayMinutes").value(85))
            .andExpect(jsonPath("$.byVehicleType", hasSize(5)))
            .andExpect(jsonPath("$.byVehicleType[0].vehicleType").value("MOTORCYCLE"))
            .andExpect(jsonPath("$.byVehicleType[0].sessions").value(1))
            .andExpect(jsonPath("$.byVehicleType[1].vehicleType").value("CAR"))
            .andExpect(jsonPath("$.byVehicleType[1].sessions").value(2))
            .andExpect(jsonPath("$.byVehicleType[1].revenue").value(10000.0))
            .andExpect(jsonPath("$.byVehicleType[1].averageStayMinutes").value(105))
            .andExpect(jsonPath("$.byVehicleType[2].sessions").value(0))
            .andExpect(jsonPath("$.daily", hasSize(2)))
            .andExpect(jsonPath("$.daily[0].date").value(yesterday.toString()))
            .andExpect(jsonPath("$.daily[0].revenue").value(5000.0))
            .andExpect(jsonPath("$.daily[1].sessions").value(2))
            .andExpect(jsonPath("$.daily[1].revenue").value(6500.0));
    }

    @Test
    @DisplayName("sin fechas usa los últimos 30 días; ampliando el rango entra la sesión de hace 40 días")
    void rangoPorDefecto() throws Exception {
        getAs("/api/reports/summary")
            .andExpect(jsonPath("$.sessions").value(3))
            .andExpect(jsonPath("$.daily", hasSize(30)));

        getAs("/api/reports/summary?from=" + today.minusDays(40) + "&to=" + today)
            .andExpect(jsonPath("$.sessions").value(4))
            .andExpect(jsonPath("$.totalRevenue").value(17500.0));
    }

    @Test
    @DisplayName("listado: solo salidas cobradas, de la más reciente a la más antigua, con estancia y monto")
    void listado() throws Exception {
        getAs("/api/reports/sessions?from=" + yesterday + "&to=" + today)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalItems").value(3))
            .andExpect(jsonPath("$.items", hasSize(3)))
            .andExpect(jsonPath("$.items[0].plate").value("AD123CD"))
            .andExpect(jsonPath("$.items[0].vehicleTypeLabel").value("Auto"))
            .andExpect(jsonPath("$.items[0].stayMinutes").value(120))
            .andExpect(jsonPath("$.items[0].stayText").value("2 h 00 min"))
            .andExpect(jsonPath("$.items[0].amount").value(5000.0))
            .andExpect(jsonPath("$.items[1].plate").value("AC123CD"))
            .andExpect(jsonPath("$.items[2].plate").value("AB123CD"));
    }

    @Test
    @DisplayName("listado: filtros por tipo y por patente (parcial, sin importar guiones ni mayúsculas) y paginación")
    void filtrosYPaginacion() throws Exception {
        String period = "from=" + yesterday + "&to=" + today;

        getAs("/api/reports/sessions?" + period + "&type=MOTORCYCLE")
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].plate").value("AC123CD"));

        getAs("/api/reports/sessions?" + period + "&plate=ac-12")
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].plate").value("AC123CD"));

        mockMvc.perform(get("/api/reports/sessions").with(ADMIN)
                .param("from", yesterday.toString()).param("to", today.toString())
                .param("plate", "%"))
            .andExpect(jsonPath("$.totalItems").value(3));

        getAs("/api/reports/sessions?" + period + "&page=1&size=2")
            .andExpect(jsonPath("$.totalItems").value(3))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.items[0].plate").value("AB123CD"));
    }

    @Test
    @DisplayName("rangos o parámetros inválidos: 422 por regla de negocio, 400 por formato")
    void invalidos() throws Exception {
        getAs("/api/reports/summary?from=" + today + "&to=" + yesterday).andExpect(status().isUnprocessableEntity());
        getAs("/api/reports/summary?from=" + today.minusDays(400) + "&to=" + today)
            .andExpect(status().isUnprocessableEntity());
        getAs("/api/reports/summary?from=ayer").andExpect(status().isBadRequest());
        getAs("/api/reports/sessions?type=BICI").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("dashboard: KPIs de hoy, ocupación, ganancia por tipo y horas pico")
    void dashboard() throws Exception {
        getAs("/api/dashboard?days=7")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.generatedAt").exists())
            .andExpect(jsonPath("$.days").value(7))
            .andExpect(jsonPath("$.today.date").value(today.toString()))
            .andExpect(jsonPath("$.today.entries").value(3))
            .andExpect(jsonPath("$.today.exits").value(2))
            .andExpect(jsonPath("$.today.revenue").value(6500.0))
            .andExpect(jsonPath("$.occupancy.parked").value(1))
            .andExpect(jsonPath("$.occupancy.capacity").value(50))
            .andExpect(jsonPath("$.occupancy.available").value(49))
            .andExpect(jsonPath("$.occupancy.percent").value(2))
            .andExpect(jsonPath("$.occupancy.byType", hasSize(5)))
            .andExpect(jsonPath("$.occupancy.byType[2].vehicleType").value("PICKUP"))
            .andExpect(jsonPath("$.occupancy.byType[2].count").value(1))
            .andExpect(jsonPath("$.periodRevenue").value(11500.0))
            .andExpect(jsonPath("$.dailyRevenue", hasSize(7)))
            .andExpect(jsonPath("$.dailyRevenue[6].revenue").value(6500.0))
            .andExpect(jsonPath("$.dailyRevenue[5].revenue").value(5000.0))
            .andExpect(jsonPath("$.dailyRevenue[0].revenue").value(0.0))
            .andExpect(jsonPath("$.revenueByType", hasSize(5)))
            .andExpect(jsonPath("$.revenueByType[1].revenue").value(10000.0));
    }

    @Test
    @DisplayName("dashboard: 24 horas pico en hora argentina; hay empate y gana la más temprana")
    void horasPico() throws Exception {
        getAs("/api/dashboard?days=7")
            .andExpect(jsonPath("$.peakHours", hasSize(24)))
            .andExpect(jsonPath("$.peakHours[0].hour").value(0))
            .andExpect(jsonPath("$.peakHours[0].entries").value(0))
            .andExpect(jsonPath("$.peakHours[8].entries").value(1))
            .andExpect(jsonPath("$.peakHours[9].entries").value(1))
            .andExpect(jsonPath("$.peakHours[10].entries").value(1))
            .andExpect(jsonPath("$.peakHours[22].entries").value(1))
            .andExpect(jsonPath("$.peakHour").value(8));
    }

    @Test
    @DisplayName("dashboard: los días se limitan a 1..90")
    void limiteDeDias() throws Exception {
        getAs("/api/dashboard?days=1000")
            .andExpect(jsonPath("$.days").value(90))
            .andExpect(jsonPath("$.dailyRevenue", hasSize(90)));
        getAs("/api/dashboard?days=0")
            .andExpect(jsonPath("$.days").value(1))
            .andExpect(jsonPath("$.dailyRevenue", hasSize(1)));
    }
}
