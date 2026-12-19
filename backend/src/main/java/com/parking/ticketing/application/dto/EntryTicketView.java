package com.parking.ticketing.application.dto;

import com.parking.parking.domain.model.VehicleType;
import java.time.Instant;

public record EntryTicketView(String ticketNumber, BusinessProfileView business, String plate,
                              VehicleType vehicleType, String vehicleTypeLabel, Instant entryTime) {}
