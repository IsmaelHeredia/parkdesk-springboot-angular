package com.parking.parking.application.port;

import com.parking.parking.domain.model.StayDuration;
import com.parking.parking.domain.model.VehicleType;

public interface FeeQuoter {
    FeeQuote quote(VehicleType type, StayDuration stay);
}
