package io.github.hyuk.adsettlement.publisher.presentation;

import io.github.hyuk.adsettlement.publisher.business.AdPlacementService;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.AdPlacementResponseModel;
import io.github.hyuk.adsettlement.publisher.presentation.dto.AdPlacementDetailResponse;
import io.github.hyuk.adsettlement.publisher.presentation.dto.AdPlacementRequest;
import io.github.hyuk.adsettlement.publisher.presentation.dto.AdPlacementResponse;
import io.github.hyuk.adsettlement.publisher.presentation.dto.AdPlacementStatusRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdPlacementController {
    private final AdPlacementService adPlacementService;

    @PostMapping("/api/v1/publishers/{publisherId}/ad-placements")
    public ResponseEntity<AdPlacementResponse> register(
            @RequestBody @Valid AdPlacementRequest request,
            @PathVariable("publisherId") Long publisherId
    ) {
        AdPlacementResponseModel adPlacementResponseModel = adPlacementService.register(
                request.placementName(),
                publisherId,
                request.size()
        );

        AdPlacementResponse response = AdPlacementResponse.from(adPlacementResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/ad-placements/{placementId}")
    public ResponseEntity<AdPlacementDetailResponse> getAdPlacement(
            @PathVariable("placementId") Long placementId,
            @RequestAttribute("publisherId") Long publisherId
    ) {
        AdPlacementDetailResponseModel adPlacementDetailResponseModel =
                adPlacementService.getAdPlacement(placementId, publisherId);

        AdPlacementDetailResponse response = AdPlacementDetailResponse.from(adPlacementDetailResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping("/api/v1/admin/ad-placements/{placementId}/status")
    public ResponseEntity<AdPlacementResponse> updateStatus(
            @PathVariable("placementId") Long placementId,
            @RequestBody @Valid AdPlacementStatusRequest request
        ) {
        AdPlacementResponseModel adPlacementResponseModel = adPlacementService.updateStatus(placementId, request.status());

        AdPlacementResponse response = AdPlacementResponse.from(adPlacementResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
