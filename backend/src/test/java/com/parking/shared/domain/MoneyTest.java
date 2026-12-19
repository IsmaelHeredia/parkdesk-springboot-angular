package com.parking.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.shared.domain.exception.InvalidMoneyException;
import com.parking.shared.domain.model.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    @DisplayName("normaliza a 2 decimales")
    void normalizaDecimales() {
        assertThat(Money.of("1500").amount()).isEqualByComparingTo("1500.00");
        assertThat(Money.of("10.005").amount()).isEqualTo(new BigDecimal("10.01"));
    }

    @Test
    @DisplayName("dos montos iguales son iguales aunque se creen distinto")
    void igualdadPorValor() {
        assertThat(Money.ars(100)).isEqualTo(Money.of("100.00"));
    }

    @Test
    @DisplayName("rechaza montos negativos, nulos o no numéricos")
    void rechazaInvalidos() {
        assertThatThrownBy(() -> Money.of("-1")).isInstanceOf(InvalidMoneyException.class);
        assertThatThrownBy(() -> Money.of((BigDecimal) null)).isInstanceOf(InvalidMoneyException.class);
        assertThatThrownBy(() -> Money.of("abc")).isInstanceOf(InvalidMoneyException.class);
    }

    @Test
    @DisplayName("suma y multiplica")
    void operaciones() {
        assertThat(Money.ars(500).plus(Money.ars(250))).isEqualTo(Money.ars(750));
        assertThat(Money.ars(500).times(3)).isEqualTo(Money.ars(1500));
        assertThat(Money.ars(1000).times(new BigDecimal("0.5"))).isEqualTo(Money.ars(500));
    }

    @Test
    @DisplayName("compara y detecta cero")
    void comparaciones() {
        assertThat(Money.ZERO.isZero()).isTrue();
        assertThat(Money.ars(10)).isLessThan(Money.ars(20));
    }
}
