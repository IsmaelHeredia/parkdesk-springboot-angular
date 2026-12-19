package com.parking.tariff.domain.model;

import com.parking.shared.domain.model.Money;

public record FeeResult(Money amount, boolean withinTolerance, Money hourlyRate) {}
