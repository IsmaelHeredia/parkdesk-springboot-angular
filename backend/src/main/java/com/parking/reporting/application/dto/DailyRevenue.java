package com.parking.reporting.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyRevenue(LocalDate date, long sessions, BigDecimal revenue) {}
