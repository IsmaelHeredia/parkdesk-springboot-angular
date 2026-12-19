package com.parking.parking.domain.model;

import com.parking.parking.domain.exception.InvalidExitTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record StayDuration(Duration value) implements Comparable<StayDuration> {

    public static final StayDuration ZERO = new StayDuration(Duration.ZERO);

    public StayDuration {
        Objects.requireNonNull(value, "La duración no puede ser nula");
        if (value.isNegative()) {
            throw new InvalidExitTimeException("La duración no puede ser negativa");
        }
    }

    public static StayDuration between(Instant entry, Instant exit) {
        Objects.requireNonNull(entry, "La entrada no puede ser nula");
        Objects.requireNonNull(exit, "La salida no puede ser nula");
        if (exit.isBefore(entry)) {
            throw new InvalidExitTimeException(
                "La salida (" + exit + ") no puede ser anterior a la entrada (" + entry + ")");
        }
        return new StayDuration(Duration.between(entry, exit));
    }

    public static StayDuration ofMinutes(long minutes) {
        return new StayDuration(Duration.ofMinutes(minutes));
    }

    public long toMinutes() {
        return value.toMinutes();
    }

    public long toSeconds() {
        return value.toSeconds();
    }

    public String humanReadable() {
        long hours = value.toHours();
        int minutes = value.toMinutesPart();
        return hours == 0 ? minutes + " min" : hours + " h " + String.format("%02d", minutes) + " min";
    }

    @Override
    public int compareTo(StayDuration other) {
        return value.compareTo(other.value);
    }
}
