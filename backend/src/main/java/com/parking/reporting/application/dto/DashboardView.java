package com.parking.reporting.application.dto;

import com.parking.parking.domain.model.VehicleType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DashboardView(Instant generatedAt, Today today, Occupancy occupancy, int days,
                            BigDecimal periodRevenue, List<DailyRevenue> dailyRevenue,
                            List<TypeBreakdown> revenueByType, List<HourBucket> peakHours,
                            Integer peakHour) {

    public record Today(LocalDate date, long entries, long exits, BigDecimal revenue) {}

    public record Occupancy(long parked, int capacity, int available, int percent, List<ParkedType> byType) {}

    public record ParkedType(VehicleType vehicleType, String label, long count) {}

    public record HourBucket(int hour, long entries) {}
}
