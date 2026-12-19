package com.parking.parking.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.parking.domain.exception.InvalidLicensePlateException;
import com.parking.parking.domain.model.LicensePlate.Format;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class LicensePlateTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "ABC123,ARGENTINE_CAR_OLD",
        "AB123CD,ARGENTINE_CAR_MERCOSUR",
        "123ABC,ARGENTINE_MOTO_OLD",
        "A123BCD,ARGENTINE_MOTO_MERCOSUR"
    })
    @DisplayName("reconoce los formatos argentinos")
    void reconoceFormatos(String raw, Format expected) {
        LicensePlate plate = LicensePlate.of(raw);
        assertThat(plate.format()).isEqualTo(expected);
        assertThat(plate.isArgentine()).isTrue();
    }

    @Test
    @DisplayName("normaliza mayúsculas, espacios y guiones")
    void normaliza() {
        assertThat(LicensePlate.of(" ab-123 cd ").value()).isEqualTo("AB123CD");
        assertThat(LicensePlate.of("abc123")).isEqualTo(LicensePlate.of("ABC 123"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AB12", "ABCD1234", "12ABC3", "ABC-1234X5"})
    @DisplayName("of() rechaza formatos que no son argentinos")
    void rechazaNoArgentinas(String raw) {
        assertThatThrownBy(() -> LicensePlate.of(raw)).isInstanceOf(InvalidLicensePlateException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "A1", "AB#123", "ABCDEFGHIJK"})
    @DisplayName("rechaza vacías, nulas, muy cortas/largas o con símbolos")
    void rechazaInvalidas(String raw) {
        assertThatThrownBy(() -> LicensePlate.foreign(raw)).isInstanceOf(InvalidLicensePlateException.class);
    }

    @Test
    @DisplayName("foreign() acepta patentes de otros países")
    void aceptaExtranjeras() {
        LicensePlate plate = LicensePlate.foreign("ABC-1D23");
        assertThat(plate.value()).isEqualTo("ABC1D23");
        assertThat(plate.format()).isEqualTo(Format.FOREIGN);
        assertThat(plate.isArgentine()).isFalse();
    }
}
