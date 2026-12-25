package io.github.hyuk.adsettlement.advertising.presentation;

import io.github.hyuk.adsettlement.advertising.business.CreativeService;
import io.github.hyuk.adsettlement.advertising.business.model.CreativeResponseModel;
import io.github.hyuk.adsettlement.advertising.presentation.dto.CreativeRequest;
import io.github.hyuk.adsettlement.advertising.presentation.dto.CreativeResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CreativeController {
    private final CreativeService creativeService;

    @PostMapping("/api/v1/advertisements/{advertisementId}/creatives")
    public ResponseEntity<CreativeResponse> register(
            @PathVariable("advertisementId") Long advertisementId,
            @RequestAttribute("advertiserId") Long advertiserId,
            @RequestBody @Valid CreativeRequest request
    ) {
        CreativeResponseModel creativeResponseModel = creativeService.register(
                advertisementId,
                advertiserId,
                request.size(),
                request.imageUrl()
        );

        CreativeResponse response = CreativeResponse.from(creativeResponseModel);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
