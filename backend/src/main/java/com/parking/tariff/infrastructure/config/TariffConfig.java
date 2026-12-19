package com.parking.tariff.infrastructure.config;

import com.parking.tariff.domain.service.FeeCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TariffConfig {

    @Bean
    FeeCalculator feeCalculator() {
        return new FeeCalculator();
    }
}
