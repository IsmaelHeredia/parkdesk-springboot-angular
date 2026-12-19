package com.parking.reporting.application.query;

import com.parking.parking.domain.model.VehicleType;
import java.time.LocalDate;

public record SessionReportQuery(LocalDate from, LocalDate to, VehicleType vehicleType,
                                 String plate, int page, int size) {}
