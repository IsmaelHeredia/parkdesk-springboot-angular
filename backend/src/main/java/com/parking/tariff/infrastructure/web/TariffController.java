package com.parking.tariff.infrastructure.web;

import com.parking.tariff.application.command.TariffPolicyCommands;
import com.parking.tariff.application.command.UpdateTariffCommand;
import com.parking.tariff.application.dto.TariffPolicyView;
import com.parking.tariff.application.query.TariffQueries;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tariffs")
public class TariffController {

    private final TariffQueries queries;
    private final TariffPolicyCommands commands;

    public TariffController(TariffQueries queries, TariffPolicyCommands commands) {
        this.queries = queries;
        this.commands = commands;
    }

    @GetMapping
    public TariffPolicyView get() {
        return queries.current();
    }

    @PutMapping
    public TariffPolicyView update(@Valid @RequestBody UpdateTariffRequest request) {
        return commands.update(new UpdateTariffCommand(
            request.toleranceMinutes(), request.fractionMinutes(),
            request.dailyCapHours(), request.hourlyRates()));
    }

    @PostMapping("/reset")
    public TariffPolicyView reset() {
        return commands.reset();
    }
}
