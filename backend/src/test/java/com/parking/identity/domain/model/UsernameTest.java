package com.parking.identity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.identity.domain.exception.InvalidUsernameException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UsernameTest {

    @Test
    @DisplayName("normaliza a minúsculas y sin espacios en los bordes")
    void normaliza() {
        assertThat(Username.of("  Caja.Norte ").value()).isEqualTo("caja.norte");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ab", "con espacio", "ñandú", "a@b.com", "012345678901234567890123456789x"})
    @DisplayName("rechaza formatos inválidos")
    void rechaza(String raw) {
        assertThatThrownBy(() -> Username.of(raw)).isInstanceOf(InvalidUsernameException.class);
    }
}
