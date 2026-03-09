package com.skyhigh.core.api.dto;

import java.time.OffsetDateTime;

public record SeatAssignmentResponse(
        Long assignmentId,
        Long seatId,
        String seatNumber,
        String passengerId,
        Long checkInSessionId,
        Long flightId,
        OffsetDateTime assignedAt
) {
}

