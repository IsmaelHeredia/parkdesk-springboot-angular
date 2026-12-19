package com.parking.parking.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.application.port.FeeQuote;
import com.parking.parking.application.port.FeeQuoter;
import com.parking.parking.domain.event.VehicleCheckedOut;
import com.parking.parking.domain.exception.SessionNotActiveException;
import com.parking.parking.domain.exception.SessionNotFoundException;
import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import com.parking.shared.domain.model.Money;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class CheckOutVehicleUseCaseTest {

    private static final Instant ENTRY = Instant.parse("2026-11-24T15:00:00Z");
    private static final Instant NOW = ENTRY.plus(Duration.ofMinutes(95));

    @Mock ParkingSessionRepository repository;
    @Mock FeeQuoter feeQuoter;
    @Mock SessionViewAssembler assembler;
    @Mock ApplicationEventPublisher events;

    private CheckOutVehicleUseCase useCase;
    private ParkingSession session;

    @BeforeEach
    void setUp() {
        useCase = new CheckOutVehicleUseCase(repository, feeQuoter, assembler, events,
            Clock.fixed(NOW, ZoneOffset.UTC));
        session = ParkingSession.checkIn(LicensePlate.of("AB123CD"), VehicleType.CAR, ENTRY);
        session.pullEvents();
    }

    @Test
    @DisplayName("cobra el monto que informa el puerto de tarifas y completa la sesión")
    void cobraYCompleta() {
        when(repository.findById(session.id())).thenReturn(Optional.of(session));
        when(feeQuoter.quote(VehicleType.CAR, StayDuration.ofMinutes(95)))
            .thenReturn(new FeeQuote(Money.ars(5000), false, Money.ars(2500)));
        when(repository.save(any(ParkingSession.class))).thenAnswer(inv -> inv.getArgument(0));

        useCase.execute(session.id().value());

        assertThat(session.status()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.exitTime()).isEqualTo(NOW);
        assertThat(session.amountCharged()).isEqualTo(Money.ars(5000));
        verify(events).publishEvent((Object) any(VehicleCheckedOut.class));
    }

    @Test
    @DisplayName("sesión inexistente: NotFound y no consulta tarifas")
    void noExiste() {
        when(repository.findById(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID()))
            .isInstanceOf(SessionNotFoundException.class);

        verifyNoInteractions(feeQuoter);
    }

    @Test
    @DisplayName("sesión ya cobrada: no vuelve a cobrar")
    void yaCobrada() {
        session.checkOut(ENTRY.plusSeconds(60), Money.ars(100));
        session.pullEvents();
        when(repository.findById(session.id())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> useCase.execute(session.id().value()))
            .isInstanceOf(SessionNotActiveException.class);

        verifyNoInteractions(feeQuoter);
        verify(repository, never()).save(any());
    }
}
