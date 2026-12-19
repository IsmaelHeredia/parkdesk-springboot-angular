package com.parking.reporting.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RevenueSummary(LocalDate from, LocalDate to, long sessions, BigDecimal totalRevenue,
                             long averageStayMinutes, long totalStayMinutes,
                             List<TypeBreakdown> byVehicleType, List<DailyRevenue> daily) {}
