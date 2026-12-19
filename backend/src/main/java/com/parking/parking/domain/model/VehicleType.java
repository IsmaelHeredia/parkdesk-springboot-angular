package com.parking.parking.domain.model;

public enum VehicleType {
    MOTORCYCLE("Moto"),
    CAR("Auto"),
    PICKUP("Camioneta"),
    VAN("Utilitario"),
    TRUCK("Camión");

    private final String label;

    VehicleType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
