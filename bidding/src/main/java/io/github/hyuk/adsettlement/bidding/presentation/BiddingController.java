package io.github.hyuk.adsettlement.bidding.presentation;

import io.github.hyuk.adsettlement.bidding.business.BiddingService;
import io.github.hyuk.adsettlement.bidding.presentation.dto.BiddingResponse;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class BiddingController {

    private final BiddingService biddingService;

    // 광고를 못 채운 지면은 응답 목록에 없다. 하나도 못 채우면 빈 목록이다
    @GetMapping("/api/v1/bidding/requests")
    public ResponseEntity<List<BiddingResponse>> requestAdvertisements(
            @RequestParam("publisherId") @Positive Long publisherId,
            @RequestParam("placementId") @NotEmpty List<@Positive Long> placementIds,
            @RequestParam(value = "visitorId", required = false) UUID visitorId,
            @RequestHeader(value = "Origin", required = false) String origin
    ) {
        List<BiddingResponse> responses = biddingService.requestAdvertisements(
                        publisherId,
                        placementIds,
                        visitorId,
                        origin
                ).stream()
                .map(BiddingResponse::from)
                .toList();

        // 저장된 응답이 재사용되면 같은 adSelectionId가 다시 쓰이므로 저장하지 못하게 한다
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .cacheControl(CacheControl.noStore());

        // 지면 검증에서 출처 확인을 통과한 요청만 여기까지 오므로, 받은 출처를 그대로 허용한다
        if (origin != null) {
            response.header(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin)
                    .header(HttpHeaders.VARY, HttpHeaders.ORIGIN);
        }

        return response.body(responses);
    }
}
