package com.parking.tariff.infrastructure;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.VehicleType;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import com.parking.support.AbstractPostgresIT;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class TariffApiIT extends AbstractPostgresIT {

    private static final RequestPostProcessor ADMIN = user("admin");
    private static final String URL = "/api/tariffs";

    private static final String CUSTOM = """
        {"toleranceMinutes":0,"fractionMinutes":60,"dailyCapHours":null,
         "hourlyRates":{"MOTORCYCLE":1000,"CAR":4000,"PICKUP":4500,"VAN":5000,"TRUCK":7000}}""";

    @Autowired ParkingSessionRepository sessions;
    @Autowired Clock clock;

    private ResultActions putTariff(String body) throws Exception {
        return mockMvc.perform(put(URL).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    @DisplayName("sin autenticación: 401")
    void sinAutenticacion() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(CUSTOM))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(post(URL + "/reset")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("sin configuración guardada devuelve los valores por defecto para Argentina")
    void porDefecto() throws Exception {
        mockMvc.perform(get(URL).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.toleranceMinutes").value(10))
            .andExpect(jsonPath("$.fractionMinutes").value(30))
            .andExpect(jsonPath("$.dailyCapHours").value(8))
            .andExpect(jsonPath("$.rates", hasSize(5)))
            .andExpect(jsonPath("$.rates[0].vehicleType").value("MOTORCYCLE"))
            .andExpect(jsonPath("$.rates[0].label").value("Moto"))
            .andExpect(jsonPath("$.rates[0].hourlyRate").value(1500.0))
            .andExpect(jsonPath("$.rates[1].hourlyRate").value(2500.0));
    }

    @Test
    @DisplayName("editar la tarifa: se guarda, cambia el cobro de la próxima salida y aparece en el reporte")
    void editaYCobra() throws Exception {
        putTariff(CUSTOM)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.toleranceMinutes").value(0))
            .andExpect(jsonPath("$.fractionMinutes").value(60))
            .andExpect(jsonPath("$.dailyCapHours").value(nullValue()))
            .andExpect(jsonPath("$.rates[1].hourlyRate").value(4000.0));

        mockMvc.perform(get(URL).with(ADMIN)).andExpect(jsonPath("$.rates[1].hourlyRate").value(4000.0));

        ParkingSession session = ParkingSession.checkIn(
            LicensePlate.of("AB123CD"), VehicleType.CAR, clock.instant().minus(Duration.ofMinutes(61)));
        sessions.save(session);
        UUID id = session.id().value();

        mockMvc.perform(get("/api/parking/sessions/{id}", id).with(ADMIN))
            .andExpect(jsonPath("$.amount").value(8000.0))
            .andExpect(jsonPath("$.withinTolerance").value(false));

        mockMvc.perform(post("/api/parking/sessions/{id}/check-out", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(8000.0));

        mockMvc.perform(get("/api/reports/summary").with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sessions").value(1))
            .andExpect(jsonPath("$.totalRevenue").value(8000.0));
    }

    @Test
    @DisplayName("datos inválidos: 400 si rompen el formato, 422 si rompen una regla de negocio, y no se guarda nada")
    void invalidos() throws Exception {
        String tarifas = "\"hourlyRates\":{\"MOTORCYCLE\":1000,\"CAR\":4000,\"PICKUP\":4500,\"VAN\":5000,\"TRUCK\":7000}";

        putTariff("{\"toleranceMinutes\":500,\"fractionMinutes\":30," + tarifas + "}")
            .andExpect(status().isBadRequest());
        putTariff("{\"fractionMinutes\":30," + tarifas + "}")
            .andExpect(status().isBadRequest());
        putTariff("{\"toleranceMinutes\":10,\"fractionMinutes\":30,"
            + "\"hourlyRates\":{\"MOTORCYCLE\":0,\"CAR\":4000,\"PICKUP\":4500,\"VAN\":5000,\"TRUCK\":7000}}")
            .andExpect(status().isBadRequest());
        putTariff("{\"toleranceMinutes\":10,\"fractionMinutes\":30,"
            + "\"hourlyRates\":{\"MOTORCYCLE\":10.555,\"CAR\":4000,\"PICKUP\":4500,\"VAN\":5000,\"TRUCK\":7000}}")
            .andExpect(status().isBadRequest());
        putTariff("{\"toleranceMinutes\":10,\"fractionMinutes\":30,"
            + "\"hourlyRates\":{\"BICI\":100,\"CAR\":4000,\"PICKUP\":4500,\"VAN\":5000,\"TRUCK\":7000}}")
            .andExpect(status().isBadRequest());

        putTariff("{\"toleranceMinutes\":10,\"fractionMinutes\":7," + tarifas + "}")
            .andExpect(status().isUnprocessableEntity());
        putTariff("{\"toleranceMinutes\":10,\"fractionMinutes\":30,\"hourlyRates\":{\"CAR\":4000}}")
            .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get(URL).with(ADMIN))
            .andExpect(jsonPath("$.toleranceMinutes").value(10))
            .andExpect(jsonPath("$.rates[1].hourlyRate").value(2500.0));
    }

    @Test
    @DisplayName("reset restaura los valores por defecto")
    void reset() throws Exception {
        putTariff(CUSTOM).andExpect(status().isOk());

        mockMvc.perform(post(URL + "/reset").with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.toleranceMinutes").value(10))
            .andExpect(jsonPath("$.dailyCapHours").value(8))
            .andExpect(jsonPath("$.rates[1].hourlyRate").value(2500.0));
    }
}
