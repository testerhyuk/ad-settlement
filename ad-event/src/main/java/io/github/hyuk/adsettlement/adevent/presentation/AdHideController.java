package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdHideService;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdHideRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdHideController {
    private final AdHideService adHideService;

    @PostMapping("/api/v1/ad-events/hides")
    public ResponseEntity<Void> hideAdvertisement(@RequestBody @Valid AdHideRequest request) {
        adHideService.saveHide(request.impressionId(), request.reason());

        return ResponseEntity.noContent().build();
    }
}
