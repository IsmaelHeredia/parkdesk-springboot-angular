package com.parking.ticketing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.ticketing.domain.exception.InvalidBusinessProfileException;
import com.parking.ticketing.domain.model.BusinessProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BusinessProfileTest {

    private static BusinessProfile withTaxId(String taxId) {
        return new BusinessProfile("Cochera", "", taxId, "", "", 1);
    }

    @Test
    @DisplayName("los valores por defecto son válidos y llevan la leyenda de no-factura")
    void defaults() {
        BusinessProfile p = BusinessProfile.defaults();
        assertThat(p.name()).isEqualTo("Estacionamiento");
        assertThat(p.footerNote()).contains("no válido como factura");
        assertThat(p.pointOfSale()).isEqualTo(1);
        assertThat(p.taxId()).isEmpty();
    }

    @Test
    @DisplayName("recorta espacios y trata null como vacío en los campos opcionales")
    void normaliza() {
        BusinessProfile p = new BusinessProfile("  Cochera Norte ", null, null, null, null, 3);
        assertThat(p.name()).isEqualTo("Cochera Norte");
        assertThat(p.address()).isEmpty();
        assertThat(p.phone()).isEmpty();
        assertThat(p.footerNote()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"20123456786", "20-12345678-6", "30-71234567-1"})
    @DisplayName("acepta CUIT válidos y los normaliza a XX-XXXXXXXX-X")
    void cuitValido(String raw) {
        assertThat(withTaxId(raw).taxId()).matches("\\d{2}-\\d{8}-\\d");
    }

    @Test
    @DisplayName("un CUIT sin guiones queda con guiones")
    void cuitNormalizado() {
        assertThat(withTaxId("20123456786").taxId()).isEqualTo("20-12345678-6");
    }

    @ParameterizedTest
    @ValueSource(strings = {"20-12345678-5", "1234", "ab-12345678-6", "20-12345678-66"})
    @DisplayName("rechaza CUIT con dígito verificador incorrecto o formato inválido")
    void cuitInvalido(String raw) {
        assertThatThrownBy(() -> withTaxId(raw)).isInstanceOf(InvalidBusinessProfileException.class);
    }

    @Test
    @DisplayName("el nombre es obligatorio y todos los textos tienen largo máximo")
    void largos() {
        assertThatThrownBy(() -> new BusinessProfile("  ", "", "", "", "", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
        assertThatThrownBy(() -> new BusinessProfile("x".repeat(61), "", "", "", "", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
        assertThatThrownBy(() -> new BusinessProfile("Cochera", "x".repeat(121), "", "", "", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
        assertThatThrownBy(() -> new BusinessProfile("Cochera", "", "", "", "x".repeat(201), 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
    }

    @Test
    @DisplayName("rechaza saltos de línea y caracteres de control")
    void control() {
        assertThatThrownBy(() -> new BusinessProfile("Coch\nera", "", "", "", "", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
        assertThatThrownBy(() -> new BusinessProfile("Cochera", "", "", "", "linea1\r\nlinea2", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
    }

    @Test
    @DisplayName("el teléfono solo admite números, espacios, +, guiones y paréntesis")
    void telefono() {
        assertThat(new BusinessProfile("Cochera", "", "", "+54 (11) 4444-5555", "", 1).phone())
            .isEqualTo("+54 (11) 4444-5555");
        assertThatThrownBy(() -> new BusinessProfile("Cochera", "", "", "llamar!", "", 1))
            .isInstanceOf(InvalidBusinessProfileException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 10000})
    @DisplayName("el punto de venta debe estar entre 1 y 9999")
    void puntoDeVenta(int pos) {
        assertThatThrownBy(() -> new BusinessProfile("Cochera", "", "", "", "", pos))
            .isInstanceOf(InvalidBusinessProfileException.class);
    }
}
