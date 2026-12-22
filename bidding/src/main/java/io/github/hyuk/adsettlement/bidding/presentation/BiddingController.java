package io.github.hyuk.adsettlement.bidding.presentation;

import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import io.github.hyuk.adsettlement.bidding.presentation.dto.BiddingRequest;
import io.github.hyuk.adsettlement.bidding.presentation.dto.BiddingResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequiredArgsConstructor
public class BiddingController {

    private final BiddingService biddingService;

    @PostMapping("/api/v1/bidding/requests")
    public ResponseEntity<BiddingResponse> requestAdvertisement(
            @RequestBody @Valid BiddingRequest request,
            @RequestHeader(value = "Origin", required = false) String origin
    ) {
        return biddingService.requestAdvertisements(
                        request.publisherId(),
                        request.placementId(),
                        request.visitorId(),
                        origin
                )
                .map(BiddingResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}