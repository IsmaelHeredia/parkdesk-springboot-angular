package com.parking.reporting.application.dto;

import java.util.List;

public record SessionReportPage(List<SessionReportRow> items, int page, int size,
                                long totalItems, int totalPages) {}
