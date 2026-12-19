package com.parking.parking.application.dto;

import com.parking.parking.application.port.FeeQuote;
import com.parking.parking.application.port.FeeQuoter;
import com.parking.parking.domain.model.ParkingSession;
import com.parking.parking.domain.model.StayDuration;
import java.math.BigDecimal;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
public class SessionViewAssembler {

    private final FeeQuoter feeQuoter;
    private final Clock clock;

    public SessionViewAssembler(FeeQuoter feeQuoter, Clock clock) {
        this.feeQuoter = feeQuoter;
        this.clock = clock;
    }

    public ParkingSessionView toView(ParkingSession s) {
        return switch (s.status()) {
            case ACTIVE -> {
                StayDuration stay = s.stayDuration(clock.instant());
                FeeQuote quote = feeQuoter.quote(s.vehicleType(), stay);
                yield build(s, stay, quote.amount().amount(), true, quote.withinTolerance());
            }
            case COMPLETED -> {
                StayDuration stay = s.stayDuration(clock.instant());
                yield build(s, stay, s.amountCharged().amount(), false, s.amountCharged().isZero());
            }
            case CANCELLED -> build(s, StayDuration.ZERO, null, false, false);
        };
    }

    private ParkingSessionView build(ParkingSession s, StayDuration stay, BigDecimal amount,
                                     boolean estimated, boolean withinTolerance) {
        return new ParkingSessionView(
            s.id().value(), s.plate().value(), s.vehicleType(), s.vehicleType().label(),
            s.entryTime(), s.exitTime(), amount, estimated, s.status(),
            stay.toMinutes(), stay.humanReadable(), withinTolerance);
    }
}
