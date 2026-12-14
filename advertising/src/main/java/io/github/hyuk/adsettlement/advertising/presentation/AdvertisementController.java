package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.AdvertisementService;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertisementResponseModel;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertisementDetailResponse;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertisementRequest;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertisementResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdvertisementController {
    private final AdvertisementService advertisementService;

    @PostMapping("/api/v1/advertisements")
    public ResponseEntity<AdvertisementResponse> register(@RequestBody @Valid AdvertisementRequest request) {
        AdvertisementResponseModel advertisementResponseModel = advertisementService.register(
                request.advertiserId(),
                request.advertisementName(),
                request.budgetAmount(),
                request.impressionPrice(),
                request.conversionPrice(),
                request.status(),
                request.advertisementType(),
                request.startedAt(),
                request.expiredAt(),
                request.landingUrl(),
                request.categories()
        );

        AdvertisementResponse response = AdvertisementResponse.from(advertisementResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/advertisements/{advertisementId}")
    public ResponseEntity<AdvertisementDetailResponse> getAdvertisement(
            @PathVariable("advertisementId") Long advertisementId
    ) {
        AdvertisementDetailResponseModel advertisementDetailResponseModel =
                advertisementService.getAdvertisement(advertisementId);

        AdvertisementDetailResponse response = AdvertisementDetailResponse.from(advertisementDetailResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
