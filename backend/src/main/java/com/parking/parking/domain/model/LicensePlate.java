package com.parking.parking.domain.model;

import com.parking.parking.domain.exception.InvalidLicensePlateException;
import java.util.Locale;
import java.util.regex.Pattern;

public record LicensePlate(String value) {

    public enum Format {
        ARGENTINE_CAR_OLD,
        ARGENTINE_CAR_MERCOSUR,
        ARGENTINE_MOTO_OLD,
        ARGENTINE_MOTO_MERCOSUR,
        FOREIGN
    }

    private static final Pattern CAR_OLD = Pattern.compile("[A-Z]{3}\\d{3}");
    private static final Pattern CAR_MERCOSUR = Pattern.compile("[A-Z]{2}\\d{3}[A-Z]{2}");
    private static final Pattern MOTO_OLD = Pattern.compile("\\d{3}[A-Z]{3}");
    private static final Pattern MOTO_MERCOSUR = Pattern.compile("[A-Z]\\d{3}[A-Z]{3}");
    private static final Pattern GENERIC = Pattern.compile("[A-Z0-9]{4,10}");

    public LicensePlate {
        value = normalize(value);
        if (!GENERIC.matcher(value).matches()) {
            throw new InvalidLicensePlateException(
                "Patente inválida: debe tener entre 4 y 10 letras o números");
        }
    }

    public static LicensePlate of(String raw) {
        LicensePlate plate = new LicensePlate(raw);
        if (plate.format() == Format.FOREIGN) {
            throw new InvalidLicensePlateException(
                "Formato argentino inválido: " + plate.value()
                    + ". Use ABC123, AB123CD, 123ABC o A123BCD, o registre como extranjera");
        }
        return plate;
    }

    public static LicensePlate foreign(String raw) {
        return new LicensePlate(raw);
    }

    public Format format() {
        if (CAR_OLD.matcher(value).matches()) return Format.ARGENTINE_CAR_OLD;
        if (CAR_MERCOSUR.matcher(value).matches()) return Format.ARGENTINE_CAR_MERCOSUR;
        if (MOTO_OLD.matcher(value).matches()) return Format.ARGENTINE_MOTO_OLD;
        if (MOTO_MERCOSUR.matcher(value).matches()) return Format.ARGENTINE_MOTO_MERCOSUR;
        return Format.FOREIGN;
    }

    public boolean isArgentine() {
        return format() != Format.FOREIGN;
    }

    private static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidLicensePlateException("La patente es obligatoria");
        }
        return raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return value;
    }
}
