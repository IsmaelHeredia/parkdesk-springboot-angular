package com.parking.tariff.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.domain.exception.InvalidTariffException;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TariffPolicyTest {

    @Test
    @DisplayName("los valores por defecto son válidos y cubren todos los tipos")
    void defaults() {
        TariffPolicy policy = TariffPolicy.defaults();
        assertThat(policy.toleranceMinutes()).isEqualTo(10);
        assertThat(policy.fractionMinutes()).isEqualTo(30);
        assertThat(policy.hasDailyCap()).isTrue();
        for (VehicleType type : VehicleType.values()) {
            assertThat(policy.rateFor(type).isZero()).isFalse();
        }
        assertThat(policy.rateFor(VehicleType.CAR)).isEqualTo(Money.ars(2500));
    }

    @Test
    @DisplayName("tope diario: con tope usa tarifa x horas, sin tope tarifa x 24")
    void topeDiario() {
        TariffPolicy policy = TariffPolicy.defaults();
        assertThat(policy.maxChargePerDay(VehicleType.CAR)).isEqualTo(Money.ars(20000));
        assertThat(policy.withDailyCapHours(null).maxChargePerDay(VehicleType.CAR)).isEqualTo(Money.ars(60000));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 121})
    @DisplayName("rechaza tolerancias fuera de rango")
    void toleranciaInvalida(int minutes) {
        assertThatThrownBy(() -> TariffPolicy.defaults().withTolerance(minutes))
            .isInstanceOf(InvalidTariffException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -5, 7, 25, 45, 90})
    @DisplayName("rechaza fracciones que no dividen 60")
    void fraccionInvalida(int minutes) {
        assertThatThrownBy(() -> TariffPolicy.defaults().withFraction(minutes))
            .isInstanceOf(InvalidTariffException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 25})
    @DisplayName("rechaza tope diario fuera de 1..24")
    void topeInvalido(int hours) {
        assertThatThrownBy(() -> TariffPolicy.defaults().withDailyCapHours(hours))
            .isInstanceOf(InvalidTariffException.class);
    }

    @Test
    @DisplayName("rechaza tarifas faltantes o en cero")
    void tarifasInvalidas() {
        assertThatThrownBy(() -> new TariffPolicy(10, 30, 8, Map.of(VehicleType.CAR, Money.ars(1000))))
            .isInstanceOf(InvalidTariffException.class);
        assertThatThrownBy(() -> TariffPolicy.defaults().withRate(VehicleType.CAR, Money.ZERO))
            .isInstanceOf(InvalidTariffException.class);
    }

    @Test
    @DisplayName("los cambios devuelven una política nueva y no tocan la original")
    void inmutable() {
        TariffPolicy original = TariffPolicy.defaults();
        TariffPolicy changed = original.withRate(VehicleType.CAR, Money.ars(4000)).withTolerance(15);

        assertThat(original.rateFor(VehicleType.CAR)).isEqualTo(Money.ars(2500));
        assertThat(original.toleranceMinutes()).isEqualTo(10);
        assertThat(changed.rateFor(VehicleType.CAR)).isEqualTo(Money.ars(4000));
        assertThat(changed.toleranceMinutes()).isEqualTo(15);
    }
}
