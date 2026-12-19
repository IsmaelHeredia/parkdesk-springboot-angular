package com.parking.reporting.infrastructure.web;

import com.parking.parking.domain.model.VehicleType;
import com.parking.reporting.application.dto.RevenueSummary;
import com.parking.reporting.application.dto.SessionReportPage;
import com.parking.reporting.application.query.ReportingQueries;
import com.parking.reporting.application.query.SessionReportQuery;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportingQueries queries;

    public ReportController(ReportingQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/sessions")
    public SessionReportPage sessions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) VehicleType type,
            @RequestParam(required = false) String plate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.sessions(new SessionReportQuery(from, to, type, plate, page, size));
    }

    @GetMapping("/summary")
    public RevenueSummary summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return queries.summary(from, to);
    }
}
