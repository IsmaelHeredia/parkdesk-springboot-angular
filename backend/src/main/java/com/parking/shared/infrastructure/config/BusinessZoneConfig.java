package com.parking.shared.infrastructure.config;

import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BusinessZoneConfig {

    @Bean(name = "businessZone")
    ZoneId businessZone(@Value("${app.business-zone:America/Argentina/Buenos_Aires}") String zone) {
        return ZoneId.of(zone);
    }
}
