package com.skyhigh.core.api.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CheckInSessionResponse(
        Long id,
        Long flightId,
        String passengerId,
        String status,
        BigDecimal totalBaggageWeight,
        boolean requiresAdditionalFee,
        Long paymentId,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

