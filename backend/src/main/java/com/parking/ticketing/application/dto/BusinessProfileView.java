package com.parking.ticketing.application.dto;

import com.parking.ticketing.domain.model.BusinessProfile;

public record BusinessProfileView(String name, String address, String taxId, String phone,
                                  String footerNote, int pointOfSale) {

    public static BusinessProfileView from(BusinessProfile p) {
        return new BusinessProfileView(p.name(), p.address(), p.taxId(), p.phone(),
            p.footerNote(), p.pointOfSale());
    }
}
