package com.parking.parking.infrastructure;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class ParkingApiIT extends AbstractPostgresIT {

    private static final RequestPostProcessor ADMIN = user("admin");
    private static final String BASE = "/api/parking/sessions";

    @Autowired ParkingSessionRepository repository;
    @Autowired Clock clock;

    private ResultActions checkIn(String body) throws Exception {
        return mockMvc.perform(post(BASE).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions checkIn(String plate, String type) throws Exception {
        return checkIn("{\"plate\":\"" + plate + "\",\"vehicleType\":\"" + type + "\"}");
    }

    private String checkInAndGetId(String plate) throws Exception {
        String json = checkIn(plate, "CAR").andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    @Test
    @DisplayName("sin autenticación todo devuelve 401")
    void sinAutenticacion() throws Exception {
        mockMvc.perform(get(BASE + "/active")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("registra un ingreso y aparece en los vehículos activos")
    void ingresoYListado() throws Exception {
        checkIn("ab 123 cd", "CAR")
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.plate").value("AB123CD"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.vehicleTypeLabel").value("Auto"))
            .andExpect(jsonPath("$.amountEstimated").value(true))
            .andExpect(jsonPath("$.withinTolerance").value(true));

        mockMvc.perform(get(BASE + "/active").with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].plate").value("AB123CD"));
    }

    @Test
    @DisplayName("la misma patente no puede ingresar dos veces")
    void patenteDuplicada() throws Exception {
        checkIn("AB123CD", "CAR").andExpect(status().isCreated());
        checkIn("ab-123-cd", "PICKUP").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("patente inválida: 422; extranjera marcada como tal: 201")
    void patentes() throws Exception {
        checkIn("XX", "CAR").andExpect(status().isUnprocessableEntity());
        checkIn("ABCD123", "CAR").andExpect(status().isUnprocessableEntity());
        checkIn("{\"plate\":\"ABCD123\",\"vehicleType\":\"CAR\",\"foreignPlate\":true}")
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("datos mal formados devuelven 400")
    void validacion() throws Exception {
        checkIn("AB123CD", "BIKE").andExpect(status().isBadRequest());
        checkIn("{\"plate\":\"AB123CD\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.vehicleType").exists());
        checkIn("{\"plate\":\"\",\"vehicleType\":\"CAR\"}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("la salida cobra según la tarifa por defecto y no se puede cobrar dos veces")
    void salida() throws Exception {
        ParkingSession session = ParkingSession.checkIn(
            LicensePlate.of("AB123CD"), VehicleType.CAR, clock.instant().minus(Duration.ofMinutes(95)));
        repository.save(session);
        UUID id = session.id().value();

        mockMvc.perform(get(BASE + "/{id}", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amountEstimated").value(true))
            .andExpect(jsonPath("$.amount").value(5000.0));

        mockMvc.perform(post(BASE + "/{id}/check-out", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"))
            .andExpect(jsonPath("$.amount").value(5000.0))
            .andExpect(jsonPath("$.amountEstimated").value(false))
            .andExpect(jsonPath("$.stayMinutes").value(95));

        mockMvc.perform(post(BASE + "/{id}/check-out", id).with(ADMIN))
            .andExpect(status().isConflict());

        mockMvc.perform(get(BASE + "/active").with(ADMIN)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("una salida dentro de la tolerancia no se cobra")
    void salidaGratis() throws Exception {
        String id = checkInAndGetId("AB123CD");
        mockMvc.perform(post(BASE + "/{id}/check-out", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(0.0))
            .andExpect(jsonPath("$.withinTolerance").value(true));
    }

    @Test
    @DisplayName("anular libera la patente y no permite cobrar")
    void anular() throws Exception {
        String id = checkInAndGetId("AB123CD");

        mockMvc.perform(post(BASE + "/{id}/cancel", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.amount").doesNotExist());

        mockMvc.perform(post(BASE + "/{id}/check-out", id).with(ADMIN)).andExpect(status().isConflict());
        checkIn("AB123CD", "CAR").andExpect(status().isCreated());
    }

    @Test
    @DisplayName("sesión inexistente: 404; id mal formado: 400")
    void noExiste() throws Exception {
        mockMvc.perform(get(BASE + "/{id}", UUID.randomUUID()).with(ADMIN)).andExpect(status().isNotFound());
        mockMvc.perform(post(BASE + "/{id}/check-out", UUID.randomUUID()).with(ADMIN))
            .andExpect(status().isNotFound());
        mockMvc.perform(get(BASE + "/no-es-uuid").with(ADMIN)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("lista los tipos de vehículo para la UI")
    void tipos() throws Exception {
        mockMvc.perform(get("/api/parking/vehicle-types").with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(5)))
            .andExpect(jsonPath("$[0].value").value("MOTORCYCLE"))
            .andExpect(jsonPath("$[0].label").value("Moto"));
    }

    @Test
    @DisplayName("el índice único de PostgreSQL impide dos sesiones activas con la misma patente")
    void indiceUnico() {
        LicensePlate plate = LicensePlate.of("AB123CD");
        repository.save(ParkingSession.checkIn(plate, VehicleType.CAR, clock.instant()));

        assertThatThrownBy(() ->
            repository.save(ParkingSession.checkIn(plate, VehicleType.MOTORCYCLE, clock.instant())))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
