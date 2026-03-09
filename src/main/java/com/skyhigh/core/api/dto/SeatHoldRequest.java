package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.NotBlank;

public record SeatHoldRequest(
        @NotBlank String passengerId
) {
}

