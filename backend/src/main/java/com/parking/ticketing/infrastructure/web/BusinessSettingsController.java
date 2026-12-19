package com.parking.ticketing.infrastructure.web;

import com.parking.ticketing.application.command.BusinessProfileCommands;
import com.parking.ticketing.application.command.UpdateBusinessProfileCommand;
import com.parking.ticketing.application.dto.BusinessProfileView;
import com.parking.ticketing.application.query.BusinessProfileQueries;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings/business")
public class BusinessSettingsController {

    private final BusinessProfileQueries queries;
    private final BusinessProfileCommands commands;

    public BusinessSettingsController(BusinessProfileQueries queries, BusinessProfileCommands commands) {
        this.queries = queries;
        this.commands = commands;
    }

    @GetMapping
    public BusinessProfileView get() {
        return queries.current();
    }

    @PutMapping
    public BusinessProfileView update(@Valid @RequestBody UpdateBusinessProfileRequest r) {
        return commands.update(new UpdateBusinessProfileCommand(
            r.name(), r.address(), r.taxId(), r.phone(), r.footerNote(), r.pointOfSale()));
    }
}
