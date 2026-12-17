package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdClickService;
import io.github.hyuk.adsettlement.adevent.business.model.AdClickResponseModel;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdClickRequest;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdClickResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdClickController {
    private final AdClickService adClickService;

    @PostMapping("/api/v1/ad-events/clicks")
    public ResponseEntity<AdClickResponse> click(
            @RequestBody @Valid AdClickRequest request,
            @RequestHeader("Idempotency-Key")UUID idempotencyKey
    ) {
        AdClickResponseModel adClickResponseModel = adClickService.saveClick(request.impressionId(), idempotencyKey);

        AdClickResponse response = AdClickResponse.from(adClickResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
