package com.skyhigh.core.api.dto;

public record SeatDto(
        Long id,
        String seatNumber,
        String seatClass,
        String state
) {
}

