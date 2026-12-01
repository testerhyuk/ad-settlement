package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdImpressionService;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdImpressionRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdImpressionController {
    private final AdImpressionService adImpressionService;

    @PostMapping("/api/v1/ad-events/impressions")
    public ResponseEntity<UUID> saveImpression(@RequestBody @Valid AdImpressionRequest request) {
        UUID impressionId = adImpressionService.saveImpression(request.adSelectionId());

        return ResponseEntity.status(HttpStatus.CREATED).body(impressionId);
    }
}
