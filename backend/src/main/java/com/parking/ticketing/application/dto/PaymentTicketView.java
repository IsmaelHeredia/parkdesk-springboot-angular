package com.parking.ticketing.application.dto;

import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentTicketView(String ticketNumber, BusinessProfileView business, String plate,
                                VehicleType vehicleType, String vehicleTypeLabel,
                                Instant entryTime, Instant exitTime,
                                long stayMinutes, String stayText, BigDecimal total) {}
