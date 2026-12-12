package io.github.hyuk.adsettlement.adevent.business.event;

import java.util.UUID;

public record ImpressionCollectedEvent(
        UUID impressionId
) {
}
