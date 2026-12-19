package com.parking.parking.application.command;

import com.parking.parking.domain.model.VehicleType;

public record CheckInCommand(String plate, VehicleType vehicleType, boolean foreignPlate) {}
