package io.github.hyuk.adsettlement.publisher.presentation;

import io.github.hyuk.adsettlement.publisher.business.PublisherService;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherDetailResponseModel;
import io.github.hyuk.adsettlement.publisher.business.model.PublisherResponseModel;
import io.github.hyuk.adsettlement.publisher.presentation.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class PublisherController {
    private final PublisherService publisherService;

    @PostMapping("/api/v1/publishers")
    public ResponseEntity<PublisherResponse> register(@RequestBody @Valid PublisherRequest request) {
        PublisherResponseModel publisherResponseModel = publisherService.register(
                request.publisherName(),
                request.siteUrl(),
                request.topics(),
                request.blockedCategories(),
                request.blockedDomains()
        );

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/publishers/{publisherId}")
    public ResponseEntity<PublisherResponse> getPublisher(@PathVariable("publisherId") Long publisherId) {
        PublisherResponseModel publisherResponseModel = publisherService.getPublisher(publisherId);

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/api/v1/publishers/{publisherId}/ad-placements")
    public ResponseEntity<PublisherDetailResponse> getPublisherWithAdPlacementList(
            @PathVariable("publisherId") Long publisherId
    ) {
        PublisherDetailResponseModel publisherDetailResponseModel = publisherService.getPublisherWithAdPlacementList(publisherId);

        PublisherDetailResponse response = PublisherDetailResponse.from(publisherDetailResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping("/api/v1/admin/publishers/{publisherId}/status")
    public ResponseEntity<PublisherResponse> updateStatus(
            @PathVariable("publisherId") Long publisherId,
            @RequestBody @Valid PublisherStatusRequest request
    ) {
        PublisherResponseModel publisherResponseModel = publisherService.updateStatus(publisherId, request.status());

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PutMapping("/api/v1/admin/publishers/{publisherId}/topics")
    public ResponseEntity<PublisherResponse> updateTopics(
            @PathVariable("publisherId") Long publisherId,
            @RequestBody @Valid PublisherTopicRequest request
    ) {
        PublisherResponseModel publisherResponseModel = publisherService.updateTopics(publisherId, request.topics());

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PutMapping("/api/v1/admin/publishers/{publisherId}/blocked-categories")
    public ResponseEntity<PublisherResponse> updateBlockedCategories(
            @PathVariable("publisherId") Long publisherId,
            @RequestBody @Valid BlockedCategoryRequest request
    ) {
        PublisherResponseModel publisherResponseModel = publisherService.updateBlockedCategories(
                publisherId,
                request.blockedCategories()
        );

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PutMapping("/api/v1/admin/publishers/{publisherId}/blocked-domains")
    public ResponseEntity<PublisherResponse> updateBlockedDomains(
            @PathVariable("publisherId") Long publisherId,
            @RequestBody @Valid BlockedDomainRequest request
    ) {
        PublisherResponseModel publisherResponseModel = publisherService.updateBlockedDomains(
                publisherId,
                request.blockedDomains()
        );

        PublisherResponse response = PublisherResponse.from(publisherResponseModel);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
