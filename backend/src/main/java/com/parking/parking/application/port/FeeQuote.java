package com.parking.parking.application.port;

import com.parking.shared.domain.model.Money;

public record FeeQuote(Money amount, boolean withinTolerance, Money hourlyRate) {}
