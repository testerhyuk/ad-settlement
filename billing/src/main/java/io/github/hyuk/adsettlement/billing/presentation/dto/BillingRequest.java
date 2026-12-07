package io.github.hyuk.adsettlement.billing.presentation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record BillingRequest(
        @NotNull
        UUID impressionId
) {
}