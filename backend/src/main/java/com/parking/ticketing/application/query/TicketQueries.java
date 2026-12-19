package com.parking.ticketing.application.query;

import com.parking.parking.domain.model.SessionStatus;
import com.parking.parking.domain.model.StayDuration;
import com.parking.shared.domain.exception.ConflictException;
import com.parking.shared.domain.exception.NotFoundException;
import com.parking.ticketing.application.dto.BusinessProfileView;
import com.parking.ticketing.application.dto.EntryTicketView;
import com.parking.ticketing.application.dto.PaymentTicketView;
import com.parking.ticketing.application.port.TicketDataRepository;
import com.parking.ticketing.application.port.TicketDataRepository.TicketData;
import com.parking.ticketing.domain.model.BusinessProfile;
import com.parking.ticketing.domain.repository.BusinessProfileRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TicketQueries {

    private final TicketDataRepository tickets;
    private final BusinessProfileRepository profiles;

    public TicketQueries(TicketDataRepository tickets, BusinessProfileRepository profiles) {
        this.tickets = tickets;
        this.profiles = profiles;
    }

    public EntryTicketView entry(UUID sessionId) {
        TicketData data = load(sessionId);
        if (data.status() == SessionStatus.CANCELLED) {
            throw new ConflictException("El ingreso fue anulado: no corresponde emitir ticket");
        }
        BusinessProfile profile = profiles.current();
        return new EntryTicketView(formatNumber(profile, data), BusinessProfileView.from(profile),
            data.plate(), data.vehicleType(), data.vehicleType().label(), data.entryTime());
    }

    public PaymentTicketView payment(UUID sessionId) {
        TicketData data = load(sessionId);
        if (data.status() != SessionStatus.COMPLETED) {
            throw new ConflictException("La sesión todavía no fue cobrada: no hay comprobante de pago");
        }
        BusinessProfile profile = profiles.current();
        StayDuration stay = StayDuration.between(data.entryTime(), data.exitTime());
        return new PaymentTicketView(formatNumber(profile, data), BusinessProfileView.from(profile),
            data.plate(), data.vehicleType(), data.vehicleType().label(),
            data.entryTime(), data.exitTime(), stay.toMinutes(), stay.humanReadable(), data.amount());
    }

    private TicketData load(UUID sessionId) {
        return tickets.find(sessionId)
            .orElseThrow(() -> new NotFoundException("No existe la sesión " + sessionId));
    }

    private static String formatNumber(BusinessProfile profile, TicketData data) {
        return String.format("%04d-%06d", profile.pointOfSale(), data.ticketNumber());
    }
}
