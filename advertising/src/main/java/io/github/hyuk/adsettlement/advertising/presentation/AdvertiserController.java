package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.AdvertiserService;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserDetailResponseModel;
import io.github.hyuk.adsettlement.advertising.business.model.AdvertiserResponseModel;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertiserDetailResponse;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertiserRequest;
import io.github.hyuk.adsettlement.advertising.presentation.dto.AdvertiserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AdvertiserController {
    private final AdvertiserService advertiserService;

    @PostMapping("/api/v1/advertisers")
    public ResponseEntity<AdvertiserResponse> register(@RequestBody @Valid AdvertiserRequest request) {
        AdvertiserResponseModel advertiserResponseModel = advertiserService.register(
                request.advertiserName(),
                request.businessRegistrationNumber()
        );

        AdvertiserResponse response = AdvertiserResponse.from(advertiserResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/advertisers/{advertiserId}")
    public ResponseEntity<AdvertiserResponse> getAdvertiser(@PathVariable("advertiserId") Long advertiserId) {
        AdvertiserResponseModel advertiserResponseModel = advertiserService.getAdvertiser(advertiserId);

        AdvertiserResponse response = AdvertiserResponse.from(advertiserResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/api/v1/advertisers/{advertiserId}/advertisements")
    public ResponseEntity<AdvertiserDetailResponse> getAdvertiserWithAdvertisementList(
            @PathVariable("advertiserId") Long advertiserId
    ) {
        AdvertiserDetailResponseModel advertiserDetailResponseModel =
                advertiserService.getAdvertiserWithAdvertisementList(advertiserId);

        AdvertiserDetailResponse response = AdvertiserDetailResponse.from(advertiserDetailResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/api/v1/admin/advertisers/{advertiserId}/block")
    public ResponseEntity<Void> blockAdvertiser(@PathVariable("advertiserId") Long advertiserId) {
        advertiserService.blockAdvertiser(advertiserId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/admin/advertisers/{advertiserId}/unblock")
    public ResponseEntity<Void> unblockAdvertiser(@PathVariable("advertiserId") Long advertiserId) {
        advertiserService.unblockAdvertiser(advertiserId);

        return ResponseEntity.noContent().build();
    }
}
