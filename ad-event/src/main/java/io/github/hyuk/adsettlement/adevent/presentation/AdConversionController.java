package io.github.hyuk.adsettlement.adevent.presentation;

import io.github.hyuk.adsettlement.adevent.business.AdConversionService;
import io.github.hyuk.adsettlement.adevent.presentation.dto.AdConversionRequest;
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
public class AdConversionController {
    private final AdConversionService adConversionService;

    @PostMapping("/api/v1/ad-events/conversions")
    public ResponseEntity<UUID> saveConversion(
            @RequestBody @Valid AdConversionRequest request,
            @RequestHeader(required = false, name = "X-Advertiser-Id") Long xAdvertiserId
    ) {
        UUID responseConversionId = adConversionService.saveConversion(
                request.clickId(),
                request.externalConversionId(),
                request.occurredAt(),
                xAdvertiserId
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(responseConversionId);
    }
}
