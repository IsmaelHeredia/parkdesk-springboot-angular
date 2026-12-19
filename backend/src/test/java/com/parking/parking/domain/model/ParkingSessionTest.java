package com.parking.parking.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.parking.domain.event.VehicleCheckedIn;
import com.parking.parking.domain.event.VehicleCheckedOut;
import com.parking.parking.domain.exception.InvalidExitTimeException;
import com.parking.parking.domain.exception.SessionNotActiveException;
import com.parking.shared.domain.model.Money;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ParkingSessionTest {

    private static final Instant ENTRY = Instant.parse("2026-11-23T12:00:00Z");
    private static final LicensePlate PLATE = LicensePlate.of("AB123CD");

    private ParkingSession session;

    @BeforeEach
    void setUp() {
        session = ParkingSession.checkIn(PLATE, VehicleType.CAR, ENTRY);
    }

    @Test
    @DisplayName("el ingreso crea una sesión activa y emite VehicleCheckedIn")
    void ingreso() {
        assertThat(session.isActive()).isTrue();
        assertThat(session.status()).isEqualTo(SessionStatus.ACTIVE);
        assertThat(session.entryTime()).isEqualTo(ENTRY);
        assertThat(session.exitTime()).isNull();
        assertThat(session.amountCharged()).isNull();

        assertThat(session.pullEvents()).singleElement().isInstanceOfSatisfying(VehicleCheckedIn.class, e -> {
            assertThat(e.sessionId()).isEqualTo(session.id());
            assertThat(e.plate()).isEqualTo(PLATE);
            assertThat(e.vehicleType()).isEqualTo(VehicleType.CAR);
        });
    }

    @Test
    @DisplayName("pullEvents entrega los eventos una sola vez")
    void eventosSeLimpian() {
        session.pullEvents();
        assertThat(session.pullEvents()).isEmpty();
    }

    @Test
    @DisplayName("la salida registra hora, monto y completa la sesión")
    void salida() {
        session.pullEvents();
        Instant exit = ENTRY.plus(Duration.ofMinutes(95));

        StayDuration stay = session.checkOut(exit, Money.ars(3000));

        assertThat(stay.toMinutes()).isEqualTo(95);
        assertThat(session.status()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(session.exitTime()).isEqualTo(exit);
        assertThat(session.amountCharged()).isEqualTo(Money.ars(3000));
        assertThat(session.isActive()).isFalse();
        assertThat(session.pullEvents()).singleElement().isInstanceOfSatisfying(VehicleCheckedOut.class, e -> {
            assertThat(e.amount()).isEqualTo(Money.ars(3000));
            assertThat(e.stay()).isEqualTo(stay);
        });
    }

    @Test
    @DisplayName("no permite salida anterior a la entrada y la sesión sigue activa")
    void salidaAnterior() {
        assertThatThrownBy(() -> session.checkOut(ENTRY.minusSeconds(60), Money.ZERO))
            .isInstanceOf(InvalidExitTimeException.class);
        assertThat(session.isActive()).isTrue();
        assertThat(session.exitTime()).isNull();
    }

    @Test
    @DisplayName("no permite cobrar dos veces la misma sesión")
    void doblePago() {
        session.checkOut(ENTRY.plusSeconds(3600), Money.ars(2000));
        assertThatThrownBy(() -> session.checkOut(ENTRY.plusSeconds(7200), Money.ars(4000)))
            .isInstanceOf(SessionNotActiveException.class);
        assertThat(session.amountCharged()).isEqualTo(Money.ars(2000));
    }

    @Test
    @DisplayName("anular deja la sesión cancelada, sin cobro")
    void anular() {
        session.cancel();
        assertThat(session.status()).isEqualTo(SessionStatus.CANCELLED);
        assertThat(session.amountCharged()).isNull();
        assertThatThrownBy(() -> session.checkOut(ENTRY.plusSeconds(60), Money.ZERO))
            .isInstanceOf(SessionNotActiveException.class);
    }

    @Test
    @DisplayName("stayDuration usa 'ahora' si sigue adentro y la salida si ya salió")
    void estanciaActual() {
        assertThat(session.stayDuration(ENTRY.plus(Duration.ofMinutes(30))).toMinutes()).isEqualTo(30);

        session.checkOut(ENTRY.plus(Duration.ofMinutes(50)), Money.ars(1000));
        assertThat(session.stayDuration(ENTRY.plus(Duration.ofHours(10))).toMinutes()).isEqualTo(50);
    }

    @Test
    @DisplayName("restore reconstruye sin emitir eventos")
    void restore() {
        ParkingSession restored = ParkingSession.restore(
            SessionId.generate(), PLATE, VehicleType.MOTORCYCLE, ENTRY,
            ENTRY.plusSeconds(600), Money.ars(500), SessionStatus.COMPLETED);

        assertThat(restored.pullEvents()).isEmpty();
        assertThat(restored.status()).isEqualTo(SessionStatus.COMPLETED);
    }

    @Test
    @DisplayName("exige patente, tipo y hora de entrada")
    void camposObligatorios() {
        assertThatThrownBy(() -> ParkingSession.checkIn(null, VehicleType.CAR, ENTRY))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ParkingSession.checkIn(PLATE, null, ENTRY))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ParkingSession.checkIn(PLATE, VehicleType.CAR, null))
            .isInstanceOf(NullPointerException.class);
    }
}
