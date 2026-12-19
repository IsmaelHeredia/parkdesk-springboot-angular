package com.parking.reporting.infrastructure.web;

import com.parking.reporting.application.dto.DashboardView;
import com.parking.reporting.application.query.ReportingQueries;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ReportingQueries queries;

    public DashboardController(ReportingQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    public DashboardView get(@RequestParam(defaultValue = "7") int days) {
        return queries.dashboard(days);
    }
}
