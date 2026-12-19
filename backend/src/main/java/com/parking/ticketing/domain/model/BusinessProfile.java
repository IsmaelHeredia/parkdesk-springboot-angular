package com.parking.ticketing.domain.model;

import com.parking.ticketing.domain.exception.InvalidBusinessProfileException;
import java.util.regex.Pattern;

public record BusinessProfile(String name, String address, String taxId, String phone,
                              String footerNote, int pointOfSale) {

    public static final String DEFAULT_FOOTER = "Comprobante no válido como factura. Conserve este ticket.";

    private static final Pattern PHONE = Pattern.compile("[0-9 +()\\-]*");
    private static final Pattern CONTROL = Pattern.compile(".*\\p{Cntrl}.*", Pattern.DOTALL);
    private static final Pattern TAX_ID = Pattern.compile("\\d{2}-?\\d{8}-?\\d");
    private static final int[] CUIT_WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    public BusinessProfile {
        name = clean(name, "El nombre", 60, true);
        address = clean(address, "La dirección", 120, false);
        phone = clean(phone, "El teléfono", 30, false);
        footerNote = clean(footerNote, "La leyenda", 200, false);
        if (!PHONE.matcher(phone).matches()) {
            throw new InvalidBusinessProfileException(
                "El teléfono solo admite números, espacios, +, guiones y paréntesis");
        }
        taxId = normalizeTaxId(taxId);
        if (pointOfSale < 1 || pointOfSale > 9999) {
            throw new InvalidBusinessProfileException("El punto de venta debe estar entre 1 y 9999");
        }
    }

    public static BusinessProfile defaults() {
        return new BusinessProfile("Estacionamiento", "", "", "", DEFAULT_FOOTER, 1);
    }

    private static String clean(String raw, String field, int max, boolean required) {
        String value = raw == null ? "" : raw.strip();
        if (CONTROL.matcher(value).matches()) {
            throw new InvalidBusinessProfileException(field + " no puede tener saltos de línea ni caracteres de control");
        }
        if (required && value.isEmpty()) {
            throw new InvalidBusinessProfileException(field + " es obligatorio");
        }
        if (value.length() > max) {
            throw new InvalidBusinessProfileException(field + " no puede superar los " + max + " caracteres");
        }
        return value;
    }

    private static String normalizeTaxId(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty()) {
            return "";
        }
        if (!TAX_ID.matcher(value).matches()) {
            throw new InvalidBusinessProfileException("El CUIT debe tener 11 dígitos (formato XX-XXXXXXXX-X)");
        }
        String digits = value.replace("-", "");
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += (digits.charAt(i) - '0') * CUIT_WEIGHTS[i];
        }
        int remainder = sum % 11;
        int expected = remainder == 0 ? 0 : 11 - remainder;
        if (expected == 10 || expected != digits.charAt(10) - '0') {
            throw new InvalidBusinessProfileException("El CUIT es inválido (el dígito verificador no coincide)");
        }
        return digits.substring(0, 2) + "-" + digits.substring(2, 10) + "-" + digits.substring(10);
    }
}
