package com.parking.ticketing.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class TicketApiIT extends AbstractPostgresIT {

    private static final RequestPostProcessor ADMIN = user("admin");
    private static final String SETTINGS = "/api/settings/business";
    private static final String NUMBER_PATTERN = "\\d{4}-\\d{6,}";

    @Autowired ParkingSessionRepository sessions;
    @Autowired Clock clock;

    private String checkIn(String plate) throws Exception {
        String json = mockMvc.perform(post("/api/parking/sessions").with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"plate\":\"" + plate + "\",\"vehicleType\":\"CAR\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private String entryNumber(String id) throws Exception {
        String json = mockMvc.perform(get("/api/tickets/{id}/entry", id).with(ADMIN))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.ticketNumber");
    }

    private static long sequencePart(String ticketNumber) {
        return Long.parseLong(ticketNumber.substring(ticketNumber.indexOf('-') + 1));
    }

    private ResultActions putSettings(String body) throws Exception {
        return mockMvc.perform(put(SETTINGS).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    @DisplayName("sin autenticación: 401")
    void sinAutenticacion() throws Exception {
        UUID id = UUID.randomUUID();
        mockMvc.perform(get("/api/tickets/{id}/entry", id)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tickets/{id}/payment", id)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(SETTINGS)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(SETTINGS).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("ticket de ingreso: datos del vehículo, local por defecto y número correlativo")
    void ingreso() throws Exception {
        String id = checkIn("AB123CD");

        mockMvc.perform(get("/api/tickets/{id}/entry", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ticketNumber").value(matchesPattern(NUMBER_PATTERN)))
            .andExpect(jsonPath("$.ticketNumber").value(org.hamcrest.Matchers.startsWith("0001-")))
            .andExpect(jsonPath("$.plate").value("AB123CD"))
            .andExpect(jsonPath("$.vehicleTypeLabel").value("Auto"))
            .andExpect(jsonPath("$.entryTime").exists())
            .andExpect(jsonPath("$.business.name").value("Estacionamiento"))
            .andExpect(jsonPath("$.business.footerNote").value(org.hamcrest.Matchers.containsString("no válido como factura")));
    }

    @Test
    @DisplayName("los números son correlativos y el mismo ticket siempre tiene el mismo número")
    void correlativos() throws Exception {
        String first = checkIn("AB123CD");
        String second = checkIn("AC123CD");

        String n1 = entryNumber(first);
        String n2 = entryNumber(second);

        assertThat(sequencePart(n2)).isEqualTo(sequencePart(n1) + 1);
        assertThat(entryNumber(first)).isEqualTo(n1);
    }

    @Test
    @DisplayName("ticket de pago: 409 hasta cobrar; después trae estancia, total y el mismo número que el ingreso")
    void pago() throws Exception {
        ParkingSession session = ParkingSession.checkIn(
            LicensePlate.of("AB123CD"), VehicleType.CAR, clock.instant().minus(Duration.ofMinutes(95)));
        sessions.save(session);
        String id = session.id().value().toString();
        String entryNumber = entryNumber(id);

        mockMvc.perform(get("/api/tickets/{id}/payment", id).with(ADMIN)).andExpect(status().isConflict());

        mockMvc.perform(post("/api/parking/sessions/{id}/check-out", id).with(ADMIN)).andExpect(status().isOk());

        mockMvc.perform(get("/api/tickets/{id}/payment", id).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ticketNumber").value(entryNumber))
            .andExpect(jsonPath("$.plate").value("AB123CD"))
            .andExpect(jsonPath("$.stayMinutes").value(95))
            .andExpect(jsonPath("$.stayText").value("1 h 35 min"))
            .andExpect(jsonPath("$.total").value(5000.0))
            .andExpect(jsonPath("$.exitTime").exists());

        mockMvc.perform(get("/api/tickets/{id}/entry", id).with(ADMIN)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("un ingreso anulado no tiene ticket; una sesión inexistente da 404; un id mal formado da 400")
    void anuladoYNoExiste() throws Exception {
        String id = checkIn("AB123CD");
        mockMvc.perform(post("/api/parking/sessions/{id}/cancel", id).with(ADMIN)).andExpect(status().isOk());

        mockMvc.perform(get("/api/tickets/{id}/entry", id).with(ADMIN)).andExpect(status().isConflict());
        mockMvc.perform(get("/api/tickets/{id}/entry", UUID.randomUUID()).with(ADMIN)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tickets/{id}/payment", UUID.randomUUID()).with(ADMIN)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tickets/no-es-uuid/entry").with(ADMIN)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("sin configuración guardada devuelve los datos por defecto")
    void ajustesPorDefecto() throws Exception {
        mockMvc.perform(get(SETTINGS).with(ADMIN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Estacionamiento"))
            .andExpect(jsonPath("$.taxId").value(""))
            .andExpect(jsonPath("$.pointOfSale").value(1));
    }

    @Test
    @DisplayName("editar los datos del local: se guardan, se normaliza el CUIT y se reflejan en los tickets")
    void editaLocal() throws Exception {
        putSettings("""
            {"name":"Cochera Norte","address":"Av. Siempre Viva 123","taxId":"20123456786",
             "phone":"+54 11 4444-5555","footerNote":"Gracias por su visita","pointOfSale":7}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.taxId").value("20-12345678-6"))
            .andExpect(jsonPath("$.pointOfSale").value(7));

        mockMvc.perform(get(SETTINGS).with(ADMIN)).andExpect(jsonPath("$.name").value("Cochera Norte"));

        String id = checkIn("AB123CD");
        mockMvc.perform(get("/api/tickets/{id}/entry", id).with(ADMIN))
            .andExpect(jsonPath("$.ticketNumber").value(org.hamcrest.Matchers.startsWith("0007-")))
            .andExpect(jsonPath("$.business.name").value("Cochera Norte"))
            .andExpect(jsonPath("$.business.taxId").value("20-12345678-6"))
            .andExpect(jsonPath("$.business.footerNote").value("Gracias por su visita"));
    }

    @Test
    @DisplayName("datos inválidos: 400 por formato, 422 por regla de negocio, y no se guarda nada")
    void invalidos() throws Exception {
        putSettings("{\"name\":\"\",\"pointOfSale\":1}").andExpect(status().isBadRequest());
        putSettings("{\"name\":\"Cochera\"}").andExpect(status().isBadRequest());
        putSettings("{\"name\":\"Cochera\",\"pointOfSale\":0}").andExpect(status().isBadRequest());
        putSettings("{\"name\":\"Cochera\",\"pointOfSale\":10000}").andExpect(status().isBadRequest());

        putSettings("{\"name\":\"Cochera\",\"taxId\":\"20-12345678-5\",\"pointOfSale\":1}")
            .andExpect(status().isUnprocessableEntity());
        putSettings("{\"name\":\"Cochera\",\"phone\":\"llamar!\",\"pointOfSale\":1}")
            .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get(SETTINGS).with(ADMIN)).andExpect(jsonPath("$.name").value("Estacionamiento"));
    }
}
