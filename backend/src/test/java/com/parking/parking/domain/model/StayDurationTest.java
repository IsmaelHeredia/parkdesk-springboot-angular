package com.parking.parking.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.parking.domain.exception.InvalidExitTimeException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StayDurationTest {

    private static final Instant ENTRY = Instant.parse("2026-11-23T12:00:00Z");

    @Test
    @DisplayName("calcula la diferencia entre entrada y salida")
    void calculaEstancia() {
        StayDuration stay = StayDuration.between(ENTRY, ENTRY.plus(Duration.ofMinutes(135)));
        assertThat(stay.toMinutes()).isEqualTo(135);
        assertThat(stay.toSeconds()).isEqualTo(8100);
    }

    @Test
    @DisplayName("salida igual a la entrada da duración cero")
    void estanciaCero() {
        assertThat(StayDuration.between(ENTRY, ENTRY)).isEqualTo(StayDuration.ZERO);
    }

    @Test
    @DisplayName("rechaza salida anterior a la entrada")
    void rechazaSalidaAnterior() {
        assertThatThrownBy(() -> StayDuration.between(ENTRY, ENTRY.minusSeconds(1)))
            .isInstanceOf(InvalidExitTimeException.class);
    }

    @Test
    @DisplayName("trunca a minutos completos")
    void truncaMinutos() {
        assertThat(new StayDuration(Duration.ofSeconds(119)).toMinutes()).isEqualTo(1);
    }

    @Test
    @DisplayName("formatea para mostrar")
    void formatea() {
        assertThat(StayDuration.ofMinutes(135).humanReadable()).isEqualTo("2 h 15 min");
        assertThat(StayDuration.ofMinutes(45).humanReadable()).isEqualTo("45 min");
        assertThat(StayDuration.ofMinutes(60 * 27 + 5).humanReadable()).isEqualTo("27 h 05 min");
    }
}
