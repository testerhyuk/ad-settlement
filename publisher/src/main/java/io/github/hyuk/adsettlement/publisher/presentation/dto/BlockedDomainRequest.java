package io.github.hyuk.adsettlement.publisher.presentation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.SortedSet;

public record BlockedDomainRequest(
        @NotNull
        SortedSet<String> blockedDomains
) {
}
