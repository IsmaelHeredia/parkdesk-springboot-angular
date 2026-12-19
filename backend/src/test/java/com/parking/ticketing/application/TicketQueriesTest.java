package com.parking.ticketing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.exception.ConflictException;
import com.parking.shared.domain.exception.NotFoundException;
import com.parking.ticketing.application.dto.EntryTicketView;
import com.parking.ticketing.application.dto.PaymentTicketView;
import com.parking.ticketing.application.port.TicketDataRepository;
import com.parking.ticketing.application.port.TicketDataRepository.TicketData;
import com.parking.ticketing.application.query.TicketQueries;
import com.parking.ticketing.domain.model.BusinessProfile;
import com.parking.ticketing.domain.repository.BusinessProfileRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketQueriesTest {

    private static final Instant ENTRY = Instant.parse("2026-11-25T15:00:00Z");
    private static final Instant EXIT = Instant.parse("2026-11-25T16:35:00Z");
    private static final UUID ID = UUID.randomUUID();

    @Mock TicketDataRepository tickets;
    @Mock BusinessProfileRepository profiles;

    private TicketQueries queries;

    @BeforeEach
    void setUp() {
        queries = new TicketQueries(tickets, profiles);
    }

    private void profile() {
        when(profiles.current()).thenReturn(new BusinessProfile(
            "Cochera Norte", "Av. Siempre Viva 123", "20-12345678-6", "+54 11 4444-5555", "Gracias", 3));
    }

    private void data(SessionStatus status, Instant exit, BigDecimal amount) {
        when(tickets.find(ID)).thenReturn(Optional.of(
            new TicketData(42, "AB123CD", VehicleType.CAR, ENTRY, exit, amount, status)));
    }

    @Test
    @DisplayName("ticket de ingreso: número con punto de venta, datos del local y del vehículo")
    void ingreso() {
        data(SessionStatus.ACTIVE, null, null);
        profile();

        EntryTicketView t = queries.entry(ID);

        assertThat(t.ticketNumber()).isEqualTo("0003-000042");
        assertThat(t.business().name()).isEqualTo("Cochera Norte");
        assertThat(t.business().taxId()).isEqualTo("20-12345678-6");
        assertThat(t.plate()).isEqualTo("AB123CD");
        assertThat(t.vehicleTypeLabel()).isEqualTo("Auto");
        assertThat(t.entryTime()).isEqualTo(ENTRY);
    }

    @Test
    @DisplayName("el ingreso de una sesión ya cobrada también se puede reimprimir")
    void ingresoCobrada() {
        data(SessionStatus.COMPLETED, EXIT, new BigDecimal("5000.00"));
        profile();

        assertThat(queries.entry(ID).ticketNumber()).isEqualTo("0003-000042");
    }

    @Test
    @DisplayName("ticket de ingreso de una sesión anulada: conflicto")
    void ingresoAnulado() {
        data(SessionStatus.CANCELLED, null, null);

        assertThatThrownBy(() -> queries.entry(ID)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("ticket de pago: estancia y total de una sesión cobrada")
    void pago() {
        data(SessionStatus.COMPLETED, EXIT, new BigDecimal("5000.00"));
        profile();

        PaymentTicketView t = queries.payment(ID);

        assertThat(t.ticketNumber()).isEqualTo("0003-000042");
        assertThat(t.stayMinutes()).isEqualTo(95);
        assertThat(t.stayText()).isEqualTo("1 h 35 min");
        assertThat(t.total()).isEqualByComparingTo("5000");
        assertThat(t.exitTime()).isEqualTo(EXIT);
    }

    @Test
    @DisplayName("ticket de pago de una sesión activa o anulada: conflicto")
    void pagoNoCobrado() {
        data(SessionStatus.ACTIVE, null, null);
        assertThatThrownBy(() -> queries.payment(ID)).isInstanceOf(ConflictException.class);

        data(SessionStatus.CANCELLED, null, null);
        assertThatThrownBy(() -> queries.payment(ID)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("sesión inexistente: NotFound")
    void noExiste() {
        when(tickets.find(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> queries.entry(ID)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> queries.payment(ID)).isInstanceOf(NotFoundException.class);
    }
}
