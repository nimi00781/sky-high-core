package com.skyhigh.core.api.dto;

import jakarta.validation.constraints.NotBlank;

public record PaymentCallbackRequest(
        @NotBlank String externalPaymentId,
        @NotBlank String status
) {
}

