package com.parking.shared.domain.event;

import java.time.Instant;

public interface DomainEvent {
    Instant occurredOn();
}
