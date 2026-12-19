package com.parking.ticketing.infrastructure.persistence;

import com.parking.ticketing.domain.model.BusinessProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "business_profile")
public class BusinessProfileEntity {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 120)
    private String address;

    @Column(name = "tax_id", nullable = false, length = 13)
    private String taxId;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(name = "footer_note", nullable = false, length = 200)
    private String footerNote;

    @Column(name = "point_of_sale", nullable = false)
    private int pointOfSale;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BusinessProfileEntity() {
    }

    static BusinessProfileEntity from(BusinessProfile p, Instant now) {
        BusinessProfileEntity e = new BusinessProfileEntity();
        e.id = SINGLETON_ID;
        e.name = p.name();
        e.address = p.address();
        e.taxId = p.taxId();
        e.phone = p.phone();
        e.footerNote = p.footerNote();
        e.pointOfSale = p.pointOfSale();
        e.updatedAt = now;
        return e;
    }

    BusinessProfile toDomain() {
        return new BusinessProfile(name, address, taxId, phone, footerNote, pointOfSale);
    }
}
