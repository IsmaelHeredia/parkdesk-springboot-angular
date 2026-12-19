package com.parking.parking.domain.exception;

import com.parking.parking.domain.model.LicensePlate;
import com.parking.shared.domain.exception.ConflictException;

public class VehicleAlreadyParkedException extends ConflictException {
    public VehicleAlreadyParkedException(LicensePlate plate) {
        super("El vehículo con patente " + plate.value() + " ya se encuentra en el estacionamiento");
    }
}
