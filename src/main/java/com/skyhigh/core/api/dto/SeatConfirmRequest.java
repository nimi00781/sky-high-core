package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.NotNull;

public record SeatConfirmRequest(
        @NotNull Long checkInSessionId
) {
}

