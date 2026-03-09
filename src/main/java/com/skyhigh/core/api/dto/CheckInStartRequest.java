package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CheckInStartRequest(
        @NotNull Long flightId,
        @NotBlank String passengerId
) {
}

