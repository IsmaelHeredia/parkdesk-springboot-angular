package com.parking.tariff.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.tariff.domain.model.FeeResult;
import com.parking.tariff.domain.model.TariffPolicy;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FeeCalculatorTest {

    private final FeeCalculator calculator = new FeeCalculator();
    private final TariffPolicy defaults = TariffPolicy.defaults();

    private FeeResult fee(TariffPolicy policy, VehicleType type, long minutes) {
        return calculator.calculate(policy, type, StayDuration.ofMinutes(minutes));
    }

    @ParameterizedTest(name = "{0}, {1} min -> ${2}")
    @CsvSource({
        "CAR,0,0.00",
        "CAR,10,0.00",
        "CAR,11,1250.00",
        "CAR,30,1250.00",
        "CAR,31,2500.00",
        "CAR,60,2500.00",
        "CAR,61,3750.00",
        "MOTORCYCLE,45,1500.00",
        "TRUCK,90,7500.00",
        "CAR,300,12500.00",
        "CAR,480,20000.00",
        "CAR,540,20000.00",
        "CAR,1440,20000.00",
        "CAR,1460,21250.00",
        "CAR,1500,22500.00",
        "CAR,2880,40000.00"
    })
    void calculaSegunLaTabla(VehicleType type, long minutes, String expected) {
        assertThat(fee(defaults, type, minutes).amount()).isEqualTo(Money.of(expected));
    }

    @Test
    @DisplayName("indica si quedó dentro de la tolerancia")
    void dentroDeTolerancia() {
        assertThat(fee(defaults, VehicleType.CAR, 10).withinTolerance()).isTrue();
        assertThat(fee(defaults, VehicleType.CAR, 11).withinTolerance()).isFalse();
        assertThat(fee(defaults, VehicleType.CAR, 11).hourlyRate()).isEqualTo(Money.ars(2500));
    }

    @Test
    @DisplayName("un segundo por encima de la tolerancia ya se cobra")
    void segundoDeMas() {
        StayDuration stay = new StayDuration(Duration.ofMinutes(10).plusSeconds(1));
        assertThat(calculator.calculate(defaults, VehicleType.CAR, stay).amount()).isEqualTo(Money.ars(1250));
    }

    @Test
    @DisplayName("la tolerancia es gracia: al superarla se cobra desde el minuto cero")
    void toleranciaNoSeDescuenta() {
        assertThat(fee(defaults, VehicleType.CAR, 11).amount()).isEqualTo(Money.ars(1250));
    }

    @Test
    @DisplayName("sin tope diario, un día completo cuesta tarifa x 24")
    void sinTope() {
        TariffPolicy noCap = defaults.withDailyCapHours(null);
        assertThat(fee(noCap, VehicleType.CAR, 1440).amount()).isEqualTo(Money.ars(60000));
    }

    @Test
    @DisplayName("fracción de 15 min")
    void fraccionDe15() {
        TariffPolicy quarter = defaults.withFraction(15);
        assertThat(fee(quarter, VehicleType.CAR, 16).amount()).isEqualTo(Money.ars(1250));
    }

    @Test
    @DisplayName("fracciones con centavos se redondean a 2 decimales")
    void centavos() {
        TariffPolicy p = defaults.withFraction(20).withRate(VehicleType.CAR, Money.ars(1000));
        assertThat(fee(p, VehicleType.CAR, 15).amount()).isEqualTo(Money.of("333.33"));
        assertThat(fee(p, VehicleType.CAR, 60).amount()).isEqualTo(Money.of("1000.00"));
    }

    @Test
    @DisplayName("tolerancia cero: se cobra desde el primer segundo")
    void toleranciaCero() {
        TariffPolicy strict = defaults.withTolerance(0);
        assertThat(fee(strict, VehicleType.CAR, 0).amount()).isEqualTo(Money.ZERO);
        assertThat(fee(strict, VehicleType.CAR, 1).amount()).isEqualTo(Money.ars(1250));
    }
}
