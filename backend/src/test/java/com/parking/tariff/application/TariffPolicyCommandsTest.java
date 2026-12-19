package com.parking.tariff.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.exception.InvalidMoneyException;
import com.parking.tariff.application.command.TariffPolicyCommands;
import com.parking.tariff.application.command.UpdateTariffCommand;
import com.parking.tariff.application.dto.TariffPolicyView;
import com.parking.tariff.domain.exception.InvalidTariffException;
import com.parking.tariff.domain.model.TariffPolicy;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TariffPolicyCommandsTest {

    @Mock TariffPolicyRepository repository;

    private TariffPolicyCommands commands;

    @BeforeEach
    void setUp() {
        commands = new TariffPolicyCommands(repository);
    }

    private static Map<VehicleType, BigDecimal> allRates() {
        Map<VehicleType, BigDecimal> rates = new EnumMap<>(VehicleType.class);
        for (VehicleType t : VehicleType.values()) {
            rates.put(t, BigDecimal.valueOf(1000L * (t.ordinal() + 1)));
        }
        return rates;
    }

    @Test
    @DisplayName("actualiza la política completa y devuelve la vista")
    void actualiza() {
        when(repository.save(any(TariffPolicy.class))).thenAnswer(inv -> inv.getArgument(0));

        TariffPolicyView view = commands.update(new UpdateTariffCommand(15, 20, null, allRates()));

        ArgumentCaptor<TariffPolicy> saved = ArgumentCaptor.forClass(TariffPolicy.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().toleranceMinutes()).isEqualTo(15);
        assertThat(saved.getValue().hasDailyCap()).isFalse();

        assertThat(view.fractionMinutes()).isEqualTo(20);
        assertThat(view.dailyCapHours()).isNull();
        assertThat(view.rates()).hasSize(5);
        assertThat(view.rates().get(1).vehicleType()).isEqualTo(VehicleType.CAR);
        assertThat(view.rates().get(1).hourlyRate()).isEqualByComparingTo("2000");
    }

    @Test
    @DisplayName("falta la tarifa de un tipo de vehículo: no guarda nada")
    void faltaTarifa() {
        Map<VehicleType, BigDecimal> incompleta = new EnumMap<>(VehicleType.class);
        incompleta.put(VehicleType.CAR, BigDecimal.valueOf(2500));

        assertThatThrownBy(() -> commands.update(new UpdateTariffCommand(10, 30, 8, incompleta)))
            .isInstanceOf(InvalidTariffException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("tarifa nula, fracción inválida o tolerancia fuera de rango: no guarda nada")
    void invalidos() {
        Map<VehicleType, BigDecimal> conNula = allRates();
        conNula.put(VehicleType.TRUCK, null);

        assertThatThrownBy(() -> commands.update(new UpdateTariffCommand(10, 30, 8, conNula)))
            .isInstanceOf(InvalidMoneyException.class);
        assertThatThrownBy(() -> commands.update(new UpdateTariffCommand(10, 7, 8, allRates())))
            .isInstanceOf(InvalidTariffException.class);
        assertThatThrownBy(() -> commands.update(new UpdateTariffCommand(500, 30, 8, allRates())))
            .isInstanceOf(InvalidTariffException.class);
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("reset guarda los valores por defecto")
    void reset() {
        when(repository.save(any(TariffPolicy.class))).thenAnswer(inv -> inv.getArgument(0));

        TariffPolicyView view = commands.reset();

        verify(repository).save(TariffPolicy.defaults());
        assertThat(view.toleranceMinutes()).isEqualTo(10);
        assertThat(view.dailyCapHours()).isEqualTo(8);
    }
}
