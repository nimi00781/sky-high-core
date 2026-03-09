package com.skyhigh.core.api.dto;

import java.time.OffsetDateTime;

public record SeatHoldResponse(
        Long holdId,
        Long seatId,
        String seatNumber,
        String passengerId,
        OffsetDateTime expiresAt
) {
}

