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
    public ResponseEntity<AdvertisementResponse> register(
            @RequestAttribute("advertiserId") Long advertiserId,
            @RequestBody @Valid AdvertisementRequest request
    ) {
        AdvertisementResponseModel advertisementResponseModel = advertisementService.register(
                advertiserId,
                request.advertisementName(),
                request.budgetAmount(),
                request.averageDailyBudget(),
                request.impressionPrice(),
                request.conversionPrice(),
                request.status(),
                request.advertisementType(),
                request.startedAt(),
                request.expiredAt(),
                request.landingUrl(),
                request.topics(),
                request.categories()
        );

        AdvertisementResponse response = AdvertisementResponse.from(advertisementResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/advertisements/{advertisementId}")
    public ResponseEntity<AdvertisementDetailResponse> getAdvertisement(
            @PathVariable("advertisementId") Long advertisementId,
            @RequestAttribute("advertiserId") Long advertiserId
    ) {
        AdvertisementDetailResponseModel advertisementDetailResponseModel =
                advertisementService.getAdvertisement(advertisementId, advertiserId);

        AdvertisementDetailResponse response = AdvertisementDetailResponse.from(advertisementDetailResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/api/v1/advertisements/{advertisementId}/resume")
    public ResponseEntity<Void> resumeAdvertisement(
            @PathVariable("advertisementId") Long advertisementId,
            @RequestAttribute("advertiserId") Long advertiserId
    ) {
        advertisementService.resumeAdvertisement(advertisementId, advertiserId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/admin/advertisements/{advertisementId}/ban")
    public ResponseEntity<Void> banAdvertisement(@PathVariable("advertisementId") Long advertisementId) {
        advertisementService.banAdvertisement(advertisementId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/admin/advertisements/{advertisementId}/unban")
    public ResponseEntity<Void> unbanAdvertisement(@PathVariable("advertisementId") Long advertisementId) {
        advertisementService.unbanAdvertisement(advertisementId);

        return ResponseEntity.noContent().build();
    }
}
