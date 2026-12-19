package com.parking.parking.application.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.parking.parking.application.dto.SessionViewAssembler;
import com.parking.parking.domain.event.VehicleCheckedIn;
import com.parking.parking.domain.exception.InvalidLicensePlateException;
import com.parking.parking.domain.exception.VehicleAlreadyParkedException;
import com.parking.parking.domain.model.LicensePlate;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.VehicleType;
import com.parking.parking.domain.repository.ParkingSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class CheckInVehicleUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-11-24T15:00:00Z");

    @Mock ParkingSessionRepository repository;
    @Mock SessionViewAssembler assembler;
    @Mock ApplicationEventPublisher events;

    private CheckInVehicleUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CheckInVehicleUseCase(repository, assembler, events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("registra el ingreso con la hora del reloj, normaliza la patente y publica el evento")
    void registraIngreso() {
        when(repository.existsActiveByPlate(LicensePlate.of("AB123CD"))).thenReturn(false);
        when(repository.save(any(ParkingSession.class))).thenAnswer(inv -> inv.getArgument(0));

        useCase.execute(new CheckInCommand("ab 123 cd", VehicleType.CAR, false));

        ArgumentCaptor<ParkingSession> captor = ArgumentCaptor.forClass(ParkingSession.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().entryTime()).isEqualTo(NOW);
        assertThat(captor.getValue().plate().value()).isEqualTo("AB123CD");
        assertThat(captor.getValue().isActive()).isTrue();
        verify(events).publishEvent((Object) any(VehicleCheckedIn.class));
    }

    @Test
    @DisplayName("rechaza un vehículo que ya está adentro y no guarda nada")
    void patenteDuplicada() {
        when(repository.existsActiveByPlate(LicensePlate.of("AB123CD"))).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(new CheckInCommand("AB123CD", VehicleType.CAR, false)))
            .isInstanceOf(VehicleAlreadyParkedException.class);

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("patente no argentina: se rechaza salvo que se marque como extranjera")
    void patenteExtranjera() {
        assertThatThrownBy(() -> useCase.execute(new CheckInCommand("ABCD123", VehicleType.CAR, false)))
            .isInstanceOf(InvalidLicensePlateException.class);

        when(repository.existsActiveByPlate(LicensePlate.foreign("ABCD123"))).thenReturn(false);
        when(repository.save(any(ParkingSession.class))).thenAnswer(inv -> inv.getArgument(0));

        useCase.execute(new CheckInCommand("ABCD123", VehicleType.CAR, true));

        verify(repository).save(any(ParkingSession.class));
    }
}
