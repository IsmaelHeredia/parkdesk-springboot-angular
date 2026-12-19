package com.parking.reporting.application.dto;

import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;

public record TypeBreakdown(VehicleType vehicleType, String label, long sessions,
                            BigDecimal revenue, long averageStayMinutes) {}
