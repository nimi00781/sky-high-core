package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record BaggageItemRequest(
        @NotNull @DecimalMin("0.1") BigDecimal weightKg,
        String description
) {
}

