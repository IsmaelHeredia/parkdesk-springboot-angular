package com.parking.tariff.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.parking.parking.domain.model.VehicleType;
import com.parking.shared.domain.model.Money;
import com.parking.support.AbstractPostgresIT;
import com.parking.tariff.domain.model.TariffPolicy;
import com.parking.tariff.domain.repository.TariffPolicyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TariffPolicyRepositoryIT extends AbstractPostgresIT {

    @Autowired TariffPolicyRepository repository;

    @Test
    @DisplayName("sin configuración guardada devuelve los valores por defecto")
    void defaults() {
        assertThat(repository.current()).isEqualTo(TariffPolicy.defaults());
    }

    @Test
    @DisplayName("guarda y recupera una política personalizada")
    void guardaYRecupera() {
        TariffPolicy custom = TariffPolicy.defaults()
            .withTolerance(15).withFraction(15).withDailyCapHours(null)
            .withRate(VehicleType.CAR, Money.ars(4000));

        repository.save(custom);

        assertThat(repository.current()).isEqualTo(custom);
    }

    @Test
    @DisplayName("guardar de nuevo actualiza la única fila")
    void actualiza() {
        repository.save(TariffPolicy.defaults().withTolerance(5));
        repository.save(TariffPolicy.defaults().withTolerance(20));

        assertThat(repository.current().toleranceMinutes()).isEqualTo(20);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tariff_policy", Integer.class)).isEqualTo(1);
    }
}
