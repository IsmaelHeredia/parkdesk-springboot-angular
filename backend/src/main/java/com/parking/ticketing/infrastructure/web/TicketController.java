package com.parking.ticketing.infrastructure.web;

import com.parking.ticketing.application.dto.EntryTicketView;
import com.parking.ticketing.application.dto.PaymentTicketView;
import com.parking.ticketing.application.query.TicketQueries;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketQueries queries;

    public TicketController(TicketQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/{sessionId}/entry")
    public EntryTicketView entry(@PathVariable UUID sessionId) {
        return queries.entry(sessionId);
    }

    @GetMapping("/{sessionId}/payment")
    public PaymentTicketView payment(@PathVariable UUID sessionId) {
        return queries.payment(sessionId);
    }
}
