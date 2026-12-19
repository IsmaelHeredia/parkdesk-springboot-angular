package com.parking.tariff.application.command;

import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.util.Map;

public record UpdateTariffCommand(int toleranceMinutes, int fractionMinutes, Integer dailyCapHours,
                                  Map<VehicleType, BigDecimal> hourlyRates) {}
