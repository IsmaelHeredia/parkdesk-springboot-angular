package com.parking.ticketing.application.command;

public record UpdateBusinessProfileCommand(String name, String address, String taxId, String phone,
                                           String footerNote, int pointOfSale) {}
