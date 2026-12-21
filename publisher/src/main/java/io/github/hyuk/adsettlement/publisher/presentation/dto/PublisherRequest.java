package io.github.hyuk.adsettlement.publisher.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.SortedSet;
import java.util.TreeSet;

public record PublisherRequest(
        @NotBlank
        @Size(max = 100)
        String publisherName,

        @NotBlank
        @Size(max = 255)
        String siteUrl,

        @NotEmpty
        @Size(max = 2)
        SortedSet<String> topics,

        SortedSet<String> blockedCategories,
        SortedSet<String> blockedDomains
) {
        public PublisherRequest {
                blockedCategories = blockedCategories == null ? new TreeSet<>() : blockedCategories;
                blockedDomains = blockedDomains == null ? new TreeSet<>() : blockedDomains;
        }
}
