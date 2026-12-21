package io.github.hyuk.adsettlement.publisher.presentation.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.SortedSet;

public record PublisherTopicRequest(
        @NotEmpty
        @Size(max = 2)
        SortedSet<String> topics
) {
}
