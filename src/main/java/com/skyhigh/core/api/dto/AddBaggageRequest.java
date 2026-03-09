package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record AddBaggageRequest(
        @NotEmpty List<BaggageItemRequest> items
) {
}

