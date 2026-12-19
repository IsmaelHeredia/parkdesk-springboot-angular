package com.parking.reporting.application.dto;

import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SessionReportRow(UUID id, String plate, VehicleType vehicleType, String vehicleTypeLabel,
                               Instant entryTime, Instant exitTime, long stayMinutes, String stayText,
                               BigDecimal amount) {}
